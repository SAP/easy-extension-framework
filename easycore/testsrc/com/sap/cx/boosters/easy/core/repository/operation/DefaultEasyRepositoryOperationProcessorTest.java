/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.impl.DefaultEasyRepositoryOperationProcessor;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.ModelService;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.sap.cx.boosters.easy.core.enums.EasyEventStatusType.FAILED;
import static com.sap.cx.boosters.easy.core.enums.EasyEventStatusType.RUNNING;
import static com.sap.cx.boosters.easy.core.enums.EasyEventStatusType.SUCCESS;
import static com.sap.cx.boosters.easy.core.enums.EasyEventStatusType.WARNING;
import static com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum.INSTALL_EXTENSION;
import static com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum.REINSTALL_EXTENSION;
import static com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum.UNINSTALL_EXTENSION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
@DisplayName("DefaultEasyRepositoryOperationProcessor Tests")
class DefaultEasyRepositoryOperationProcessorTest {

    private static final EasyExtensionTaskType TASK = EasyExtensionTaskType.PROCESSEXTENSIONS;

    private final EasyExtensionService extensionService = mock(EasyExtensionService.class);
    private final EasyEventService eventService = mock(EasyEventService.class);
    private final EasyEventProcessor eventProcessor = mock(EasyEventProcessor.class);
    private final EasyLogger easyLogger = mock(EasyLogger.class);
    private final ModelService modelService = mock(ModelService.class);
    private final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
    private final EasyEventModel repositoryEvent = mock(EasyEventModel.class);
    private final List<String> processed = new ArrayList<>();
    private final DefaultEasyRepositoryOperationProcessor processor = new DefaultEasyRepositoryOperationProcessor();

    @BeforeEach
    void setUp() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("shop");
        when(repositoryEvent.getRepository()).thenReturn(repository);
        when(localEvent.getGlobalEvent()).thenReturn(repositoryEvent);
        when(extensionService.getInstalledDependents(any())).thenReturn(List.of());
        processor.setEasyExtensionService(extensionService);
        processor.setEasyEventService(eventService);
        processor.setEasyEventProcessor(eventProcessor);
        processor.setEasyLogger(easyLogger);
        processor.setModelService(modelService);
        processor.setPollIntervalMillis(1);
        processor.setTimeoutSeconds(5);
    }

    @Test
    @DisplayName("The extensions are processed in the planned order, each one when all nodes are done with the one before")
    void plannedOrder() {
        plan(EasyEventTypeEnum.INSTALL_REPOSITORY, "base", "top");
        final EasyEventModel first = event(extension("base"), INSTALL_EXTENSION, RUNNING, RUNNING, SUCCESS);
        final EasyEventModel second = event(extension("top", "base"), INSTALL_EXTENSION, WARNING);

        processor.process(localEvent);

        final InOrder order = inOrder(eventProcessor, first, easyLogger);
        order.verify(easyLogger).logStart(localEvent, TASK);
        order.verify(eventProcessor).processSynchronously(first);
        order.verify(first, atLeast(3)).getStatus();
        order.verify(eventProcessor).processSynchronously(second);
        order.verify(easyLogger).logEnd(localEvent, TASK);
        verify(easyLogger, never()).logError(any(), any(), any());
    }

    @Test
    @DisplayName("Without extensions the event ends successfully")
    void nothingToDo() {
        plan(EasyEventTypeEnum.REINSTALL_REPOSITORY);

        processor.process(localEvent);

        verify(easyLogger).logEnd(localEvent, TASK);
        verify(easyLogger, never()).logError(any(), any(), any());
        assertEquals(List.of(), processed);
    }

    @Test
    @DisplayName("Installation: what requires a failed extension is left out, the others go on")
    void installWithFailure() {
        plan(EasyEventTypeEnum.INSTALL_REPOSITORY, "base", "middle", "top", "single");
        event(extension("base"), INSTALL_EXTENSION, FAILED);
        event(extension("middle", "base"), INSTALL_EXTENSION, SUCCESS);
        event(extension("top", "com.example:middle"), INSTALL_EXTENSION, SUCCESS);
        event(extension("single"), INSTALL_EXTENSION, SUCCESS);

        processor.process(localEvent);

        assertEquals(List.of("base", "single"), processed);
        assertEquals("Extension 'base' has failed, see event 'base-event'. Extension 'middle' is left out because of 'base'."
                + " Extension 'top' is left out because of 'middle'.", error());
    }

    @Test
    @DisplayName("Uninstallation: what a failed extension requires stays installed")
    void uninstallWithFailure() {
        plan(EasyEventTypeEnum.UNINSTALL_REPOSITORY, "top", "single", "base");
        event(extension("top", "base"), UNINSTALL_EXTENSION, FAILED);
        event(extension("single"), UNINSTALL_EXTENSION, SUCCESS);
        event(extension("base"), UNINSTALL_EXTENSION, SUCCESS);

        processor.process(localEvent);

        assertEquals(List.of("top", "single"), processed);
        assertTrue(error().contains("'base' is left out because of 'top'"));
    }

    @Test
    @DisplayName("Reload: a failed extension stops no other one")
    void reloadWithFailure() {
        plan(EasyEventTypeEnum.REINSTALL_REPOSITORY, "base", "top");
        event(extension("base"), REINSTALL_EXTENSION, FAILED);
        event(extension("top", "base"), REINSTALL_EXTENSION, SUCCESS);

        processor.process(localEvent);

        assertEquals(List.of("base", "top"), processed);
        assertTrue(error().contains("'base' has failed"));
    }

    @Test
    @DisplayName("An installed extension whose update has failed is reloaded if an extension that it requires is new")
    void failedUpdateIsReloaded() {
        plan(EasyEventTypeEnum.INSTALL_REPOSITORY, "base", "top");
        final EasyExtensionModel base = extension("base");
        final EasyExtensionModel top = extension("top", "base");
        when(top.getInstalled()).thenReturn(true);
        when(extensionService.getInstalledDependents(base)).thenReturn(List.of(top));
        event(base, INSTALL_EXTENSION, SUCCESS);
        event(top, INSTALL_EXTENSION, FAILED);
        final EasyEventModel reload = event(top, REINSTALL_EXTENSION, SUCCESS);

        processor.process(localEvent);

        verify(eventProcessor).processSynchronously(reload);
        assertEquals("Extension 'top' has failed, see event 'top-event'.", error());
    }

    @Test
    @DisplayName("Exceptions are problems of the extension only")
    void exceptions() {
        plan(EasyEventTypeEnum.INSTALL_REPOSITORY, "locked", "invalid", "broken", "good");
        final EasyExtensionModel locked = extension("locked");
        when(eventService.createEvent(locked, INSTALL_EXTENSION, repositoryEvent)).thenThrow(new IllegalStateException("is running"));
        final EasyEventModel invalid = event(extension("invalid"), INSTALL_EXTENSION, FAILED);
        doThrow(new ValidationException("not valid")).when(eventProcessor).processSynchronously(invalid);
        final EasyEventModel broken = event(extension("broken"), INSTALL_EXTENSION, FAILED);
        doThrow(new NoClassDefFoundError("missing")).when(eventProcessor).processSynchronously(broken);
        event(extension("good"), INSTALL_EXTENSION, SUCCESS);

        processor.process(localEvent);

        assertEquals(List.of("good"), processed);
        assertTrue(error().contains("is running") && error().contains("not valid") && error().contains("missing"));
    }

    @Test
    @DisplayName("It does not wait for ever for a node")
    void timeout() {
        processor.setTimeoutSeconds(0);
        plan(EasyEventTypeEnum.REINSTALL_REPOSITORY, "slow", "next");
        event(extension("slow"), REINSTALL_EXTENSION, RUNNING);
        event(extension("next"), REINSTALL_EXTENSION, SUCCESS);

        processor.process(localEvent);

        assertEquals(List.of("slow", "next"), processed);
        assertEquals("Extension 'slow' is not done after 0 seconds, see event 'slow-event'.", error());
    }

    @Test
    @DisplayName("The event also ends if something unexpected happens")
    void unexpectedException() {
        plan(EasyEventTypeEnum.REINSTALL_REPOSITORY, "removed");
        final IllegalStateException exception = new IllegalStateException("no such extension");
        when(extensionService.getExtensionForRepositoryCodeAndExtensionId("shop", "removed")).thenThrow(exception);

        processor.process(localEvent);

        final InOrder order = inOrder(easyLogger);
        order.verify(easyLogger).logError(localEvent, TASK, exception);
        order.verify(easyLogger).logEnd(localEvent, TASK);
    }

    private void plan(final EasyEventTypeEnum type, final String... ids) {
        when(repositoryEvent.getType()).thenReturn(type);
        when(repositoryEvent.getPlannedExtensions()).thenReturn(List.of(ids));
    }

    private EasyExtensionModel extension(final String id, final String... required) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getGroupId()).thenReturn("com.example");
        when(extension.getId()).thenReturn(id);
        when(extension.getRequires()).thenReturn(Map.of(ExtensionDependencyType.EASY, Set.of(required)));
        when(extensionService.getExtensionForRepositoryCodeAndExtensionId("shop", id)).thenReturn(extension);
        return extension;
    }

    private EasyEventModel event(final EasyExtensionModel extension, final EasyEventTypeEnum type, final EasyEventStatusType first, final EasyEventStatusType... next) {
        final EasyEventModel event = mock(EasyEventModel.class);
        final String id = extension.getId();
        when(event.getCode()).thenReturn(id + "-event");
        when(event.getStatus()).thenReturn(first, next);
        when(eventService.createEvent(extension, type, repositoryEvent)).thenReturn(event);
        doAnswer(invocation -> processed.add(id)).when(eventProcessor).processSynchronously(event);
        return event;
    }

    private String error() {
        final ArgumentCaptor<Throwable> error = ArgumentCaptor.forClass(Throwable.class);
        verify(easyLogger).logError(eq(localEvent), eq(TASK), error.capture());
        return error.getValue().getMessage();
    }

}

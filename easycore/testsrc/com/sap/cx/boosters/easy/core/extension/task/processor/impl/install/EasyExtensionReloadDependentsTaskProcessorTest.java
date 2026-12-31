/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.EasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@UnitTest
@DisplayName("EasyExtensionReloadDependentsTaskProcessor Tests")
class EasyExtensionReloadDependentsTaskProcessorTest {

    private final EasyExtensionService extensionService = mock(EasyExtensionService.class);
    private final EasyEventService eventService = mock(EasyEventService.class);
    private final EasyEventProcessor eventProcessor = mock(EasyEventProcessor.class);
    private final EasyLogger easyLogger = mock(EasyLogger.class);
    private final EasyExtensionModel connector = extension("connector");
    private final EasyExtensionModel stripe = extension("stripe");
    private final EasyExtensionModel labels = extension("labels");
    private final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
    private final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
    private final EasyExtensionReloadDependentsTaskProcessor processor = new EasyExtensionReloadDependentsTaskProcessor();

    @BeforeEach
    void setUp() {
        final EasyEventModel event = mock(EasyEventModel.class);
        when(event.getExtension()).thenReturn(connector);
        when(localEvent.getGlobalEvent()).thenReturn(event);
        when(task.getLocalEvent()).thenReturn(localEvent);
        when(task.getType()).thenReturn(EasyExtensionTaskType.RELOADDEPENDENTS);
        processor.setEasyExtensionService(extensionService);
        processor.setEasyEventService(eventService);
        processor.setEasyEventProcessor(eventProcessor);
        processor.setEasyLogger(easyLogger);
        processor.setModelService(mock(ModelService.class));
    }

    @Test
    @DisplayName("The dependents are reloaded one after the other, in the given order")
    void reloadsInOrder() {
        when(extensionService.getInstalledDependents(connector)).thenReturn(List.of(stripe, labels));
        final EasyEventModel first = event(stripe, EasyEventStatusType.SUCCESS);
        final EasyEventModel second = event(labels, EasyEventStatusType.WARNING);

        processor.processTask(task);

        final InOrder order = inOrder(eventProcessor);
        order.verify(eventProcessor).processSynchronously(first);
        order.verify(eventProcessor).processSynchronously(second);
        verify(task, never()).setStatus(any());
    }

    @Test
    @DisplayName("A dependent that fails does not stop the others, and is a warning")
    void failedDependentIsAWarning() {
        final EasyExtensionModel broken = extension("broken");
        when(extensionService.getInstalledDependents(connector)).thenReturn(List.of(broken, stripe, labels));
        final EasyEventModel throwing = event(broken, EasyEventStatusType.RUNNING);
        doThrow(new IllegalStateException("test")).when(eventProcessor).processSynchronously(throwing);
        event(stripe, EasyEventStatusType.FAILED);
        final EasyEventModel last = event(labels, EasyEventStatusType.SUCCESS);

        processor.processTask(task);

        verify(eventProcessor).processSynchronously(last);
        verify(task).setStatus(EasyEventStatusType.WARNING);
        verify(easyLogger).logWarning(eq(localEvent), eq(EasyExtensionTaskType.RELOADDEPENDENTS), contains("broken, stripe"));
    }

    @Test
    @DisplayName("Without dependents nothing is reloaded")
    void withoutDependents() {
        when(extensionService.getInstalledDependents(connector)).thenReturn(List.of());

        processor.processTask(task);

        verifyNoInteractions(eventService, eventProcessor);
        verify(easyLogger).logMessage(eq(localEvent), eq(EasyExtensionTaskType.RELOADDEPENDENTS), anyString());
    }

    @Test
    @DisplayName("Within an action for all extensions, those of this repository that have their turn later are not reloaded")
    void laterExtensionsAreNotReloaded() {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel foreign = extension("labels");
        when(connector.getRepository()).thenReturn(repository);
        when(stripe.getRepository()).thenReturn(repository);
        when(foreign.getRepository()).thenReturn(mock(EasyRepositoryModel.class));
        final EasyExtensionModel earlier = extension("earlier");
        when(earlier.getRepository()).thenReturn(repository);
        final EasyEventModel repositoryEvent = mock(EasyEventModel.class);
        when(repositoryEvent.getPlannedExtensions()).thenReturn(List.of("earlier", "connector", "stripe", "labels"));
        final EasyEventModel event = localEvent.getGlobalEvent();
        when(event.getRepositoryEvent()).thenReturn(repositoryEvent);
        when(extensionService.getInstalledDependents(connector)).thenReturn(List.of(earlier, stripe, foreign));
        final EasyEventModel first = event(earlier, EasyEventStatusType.SUCCESS);
        final EasyEventModel second = event(foreign, EasyEventStatusType.SUCCESS);

        processor.processTask(task);

        verify(eventProcessor).processSynchronously(first);
        verify(eventProcessor).processSynchronously(second);
        verify(eventService, never()).createStartupEvents(List.of(stripe));
    }

    private static EasyExtensionModel extension(final String id) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getId()).thenReturn(id);
        return extension;
    }

    private EasyEventModel event(final EasyExtensionModel extension, final EasyEventStatusType status) {
        final EasyEventModel event = mock(EasyEventModel.class);
        when(event.getStatus()).thenReturn(status);
        when(eventService.createStartupEvents(List.of(extension))).thenReturn(List.of(event));
        return event;
    }
}

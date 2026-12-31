/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event.processor;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.processor.impl.DefaultEasyLocalEventProcessor;
import com.sap.cx.boosters.easy.core.event.validation.EasyEventValidator;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.install.AbstractEasyExtensionGroovyTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.scheduler.EasyExtensionTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProcessor;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easy.core.spring.beans.ExtensionBeansHandler;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.model.ModelService;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@UnitTest
class DefaultEasyLocalEventProcessorTest {

    @InjectMocks
    private DefaultEasyLocalEventProcessor localProcessor;

    @Mock
    private EasyRepositoryService easyRepositoryService;
    @Mock
    private EasyExtensionTaskScheduler easyExtensionTaskScheduler;
    @Mock
    private ModelService modelService;
    @Mock
    private EasyEventValidator easyExtensionEventValidator;
    @Mock
    private EasyEventValidator easyRepositoryEventValidator;
    @Mock
    private EasyEventValidator easyExtensionContentEventValidator;
    @Mock
    private EasyLocalEventModel localEvent;
    @Mock
    private EasyEventModel globalEvent;

    @Mock
    private EasyExtensionModel extension;
    @Mock
    private AbstractEasyExtensionGroovyTaskProcessor groovyTaskProcessor;

    private EasyExtensionTaskProcessor taskProcessor;

    @BeforeEach
    void setUp() throws Exception {
        localProcessor = new DefaultEasyLocalEventProcessor();
        MockitoAnnotations.openMocks(this).close();

        taskProcessor = mock(EasyExtensionTaskProcessor.class);
        Map<EasyExtensionTaskType, List<EasyExtensionTaskProcessor>> processors =
                Map.of(EasyExtensionTaskType.EXTENSIONCOPY, List.of(taskProcessor));
        localProcessor.setEasyExtensionTaskProcessors(processors);

        localProcessor.setGroovyTaskProcessors(List.of(groovyTaskProcessor));
        when(globalEvent.getExtension()).thenReturn(extension);
        when(extension.getId()).thenReturn("demo");
        when(localEvent.getGlobalEvent()).thenReturn(globalEvent);
        doNothing().when(modelService).refresh(any());
    }

    // ── validation routing ────────────────────────────────────────────────

    @Test
    void process_updateRepositoryEvent_usesRepositoryValidator() throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);
        doNothing().when(easyRepositoryEventValidator).validate(globalEvent);
        when(globalEvent.getRepository()).thenReturn(mock(com.sap.cx.boosters.easy.core.model.EasyRepositoryModel.class));
        doAnswer(inv -> null).when(easyRepositoryService).updateRepository(any(), any(), anyBoolean());

        localProcessor.process(localEvent);

        verify(easyRepositoryEventValidator).validate(globalEvent);
        verify(easyExtensionEventValidator, never()).validate(any());
    }

    @ParameterizedTest(name = "event type {0} uses extension validator")
    @EnumSource(value = EasyEventTypeEnum.class, names = {"INSTALL_EXTENSION", "REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    void process_extensionEventTypes_useExtensionValidator(EasyEventTypeEnum type) throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(type);
        doNothing().when(easyExtensionEventValidator).validate(globalEvent);
        when(localEvent.getTasks()).thenReturn(Set.of());

        localProcessor.process(localEvent);

        verify(easyExtensionEventValidator).validate(globalEvent);
        verify(easyRepositoryEventValidator, never()).validate(any());
    }

    @ParameterizedTest(name = "master {0}, this node {1}: the files are checked = {2}")
    @CsvSource({"integration, integration, true", "integration, backgroundProcessing, false", "local, local, true", "local, init, true"})
    void process_filesAreCheckedOnMasterNodeOnly(String masterNodeType, String nodeType, boolean expected) throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        when(globalEvent.getMasterNodeType()).thenReturn(masterNodeType);
        when(localEvent.getNodeType()).thenReturn(nodeType);

        localProcessor.process(localEvent);

        verify(easyExtensionContentEventValidator, times(expected ? 1 : 0)).validate(globalEvent);
    }

    @Test
    void process_wrongFiles_startsNoTask() {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        final ValidationException wrongFiles = new ValidationException("wrong files");
        doThrow(wrongFiles).when(easyExtensionContentEventValidator).validate(globalEvent);

        // Not wrapped: the callers then log a failed validation and do not notify the other nodes
        assertSame(wrongFiles, assertThrows(ValidationException.class, () -> localProcessor.process(localEvent)));

        verifyNoInteractions(easyExtensionTaskScheduler, groovyTaskProcessor, taskProcessor);
    }

    // ── extension task execution ──────────────────────────────────────────

    @ParameterizedTest(name = "event type {0} schedules and runs tasks")
    @EnumSource(value = EasyEventTypeEnum.class, names = {"INSTALL_EXTENSION", "REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    void process_extensionEvent_schedulesAndProcessesTasks(EasyEventTypeEnum type) throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(type);
        doNothing().when(easyExtensionEventValidator).validate(globalEvent);

        EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        when(task.getType()).thenReturn(EasyExtensionTaskType.EXTENSIONCOPY);
        when(localEvent.getTasks()).thenReturn(Set.of(task));

        localProcessor.process(localEvent);

        verify(easyExtensionTaskScheduler).schedule(localEvent);
        verify(taskProcessor).process(task);
    }

    @ParameterizedTest(name = "a failed task of {0} is undone: {1}")
    @CsvSource({"INSTALL_EXTENSION, true", "REINSTALL_EXTENSION, false", "UNINSTALL_EXTENSION, false"})
    void process_failedInstallation_isUndone(final EasyEventTypeEnum type, final boolean expected) throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(type);
        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        when(task.getType()).thenReturn(EasyExtensionTaskType.EXTENSIONCOPY);
        when(task.getStatus()).thenReturn(EasyEventStatusType.FAILED);
        when(localEvent.getTasks()).thenReturn(Set.of(task));
        doThrow(new IllegalStateException("undo fails")).when(taskProcessor).undo(task);

        localProcessor.process(localEvent);

        verify(taskProcessor, times(expected ? 1 : 0)).undo(task);
    }

    @Test
    void process_successfulInstallation_isNotUndone() throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        when(task.getType()).thenReturn(EasyExtensionTaskType.EXTENSIONCOPY);
        when(task.getStatus()).thenReturn(EasyEventStatusType.SUCCESS);
        when(localEvent.getTasks()).thenReturn(Set.of(task));

        localProcessor.process(localEvent);

        verify(taskProcessor, never()).undo(any());
    }

    @Test
    void process_extensionEvent_noTasks_doesNotCallProcessors() throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        doNothing().when(easyExtensionEventValidator).validate(globalEvent);
        when(localEvent.getTasks()).thenReturn(Set.of());

        localProcessor.process(localEvent);

        verify(taskProcessor, never()).process(any());
    }

    @ParameterizedTest(name = "event type {0} clears the Groovy caches of the extension on every node")
    @EnumSource(value = EasyEventTypeEnum.class, names = {"INSTALL_EXTENSION", "REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    void process_extensionEvent_evictsGroovyCaches(EasyEventTypeEnum type) throws EasyCoreException {
        when(globalEvent.getType()).thenReturn(type);
        EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        when(task.getType()).thenReturn(EasyExtensionTaskType.EXTENSIONCOPY);
        when(localEvent.getTasks()).thenReturn(Set.of(task));

        localProcessor.process(localEvent);

        // Not between the tasks: the models and the beans of one installation must share their classes
        final InOrder order = inOrder(groovyTaskProcessor, taskProcessor);
        if (type == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            order.verify(taskProcessor).process(task);
            order.verify(groovyTaskProcessor).evictCacheForExtension("demo");
        } else {
            order.verify(groovyTaskProcessor).evictCacheForExtension("demo");
            order.verify(taskProcessor).process(task);
        }
        verify(groovyTaskProcessor, times(1)).evictCacheForExtension("demo");
    }

    @ParameterizedTest(name = "task {0}: the beans of the extension are taken back = {1}")
    @CsvSource({"SUCCESS, true", "FAILED, false"})
    void process_uninstall_takesBeansBack(EasyEventStatusType status, boolean expected) throws EasyCoreException {
        final ExtensionBeansHandler handler = mock(ExtensionBeansHandler.class);
        localProcessor.setExtensionBeansHandlers(List.of(handler));
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION);
        EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        when(task.getType()).thenReturn(EasyExtensionTaskType.EXTENSIONCOPY);
        when(task.getStatus()).thenReturn(status);
        when(localEvent.getTasks()).thenReturn(Set.of(task));

        localProcessor.process(localEvent);

        verify(handler, times(expected ? 1 : 0)).unload("demo");
    }

    @Test
    void process_uninstallWithoutTasksOnThisNode_takesBeansBack() throws EasyCoreException {
        final ExtensionBeansHandler handler = mock(ExtensionBeansHandler.class);
        localProcessor.setExtensionBeansHandlers(List.of(handler));
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION);

        localProcessor.process(localEvent);

        verify(handler).unload("demo");
    }

    // ── error handling ────────────────────────────────────────────────────

    @Test
    void process_validationException_isRethrownDirectly() {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        doThrow(new ValidationException("bad")).when(easyExtensionEventValidator).validate(globalEvent);

        assertThrows(ValidationException.class, () -> localProcessor.process(localEvent));
    }

    @Test
    void process_unsupportedOperationException_isRethrownDirectly() {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        doNothing().when(easyExtensionEventValidator).validate(globalEvent);
        doThrow(new UnsupportedOperationException("unknown")).when(easyExtensionTaskScheduler).schedule(any());

        assertThrows(UnsupportedOperationException.class, () -> localProcessor.process(localEvent));
    }

    @Test
    void process_unknownEventType_throwsEasyCoreException() throws Exception {
        when(globalEvent.getType()).thenReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);
        // make it pass validation but throw during repository update
        doNothing().when(easyRepositoryEventValidator).validate(globalEvent);
        doThrow(new com.sap.cx.boosters.easy.core.exception.EasyCoreException("db error"))
                .when(easyRepositoryService).updateRepository(any(), any(), anyBoolean());

        assertThrows(EasyCoreException.class, () -> localProcessor.process(localEvent));
    }

    @ParameterizedTest
    @CsvSource({"INSTALL_REPOSITORY", "REINSTALL_REPOSITORY", "UNINSTALL_REPOSITORY"})
    void process_allExtensionsOfRepository_isDelegated(EasyEventTypeEnum type) throws EasyCoreException {
        final EasyRepositoryOperationProcessor operationProcessor = mock(EasyRepositoryOperationProcessor.class);
        localProcessor.setEasyRepositoryOperationProcessor(operationProcessor);
        when(globalEvent.getType()).thenReturn(type);

        localProcessor.process(localEvent);

        verify(operationProcessor).process(localEvent);
        verifyNoInteractions(easyExtensionTaskScheduler, easyRepositoryService, easyExtensionEventValidator, easyRepositoryEventValidator);
    }
}

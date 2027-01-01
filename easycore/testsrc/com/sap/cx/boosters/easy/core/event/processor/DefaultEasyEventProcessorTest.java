/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event.processor;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.processor.impl.DefaultEasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.model.ModelService;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@UnitTest
class DefaultEasyEventProcessorTest {

    @InjectMocks
    private DefaultEasyEventProcessor processor;

    @Mock
    private ClusterService clusterService;
    @Mock
    private EventService eventService;
    @Mock
    private EasyEventTaskScheduler easyEventTaskScheduler;
    @Mock
    private EasyEventService easyEventService;
    @Mock
    private EasyLocalEventService easyLocalEventService;
    @Mock
    private EasyLocalEventProcessor easyLocalEventProcessor;
    @Mock
    private EasyLogger easyLogger;
    @Mock
    private ModelService modelService;
    @Mock
    private EasyEventModel event;
    @Mock
    private EasyLocalEventModel localEvent;

    @BeforeEach
    void setUp() throws Exception {
        processor = new DefaultEasyEventProcessor();
        MockitoAnnotations.openMocks(this).close();
        when(event.getCode()).thenReturn("EVT-001");
        when(event.getStartup()).thenReturn(false);
        when(localEvent.getCode()).thenReturn("EVT-001-0");
        when(easyEventService.updateMasterNodeInfo(event)).thenReturn(event);
        when(easyLocalEventService.createEvent(event)).thenReturn(localEvent);
    }

    // ── process ───────────────────────────────────────────────────────────

    @Test
    void process_nullEvent_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> processor.process(null));
    }

    @Test
    void process_clusteringEnabled_schedulesForClusterProcessing() {
        when(clusterService.isClusteringEnabled()).thenReturn(true);

        processor.process(event);

        verify(easyEventTaskScheduler).schedule(event);
        verify(eventService, never()).publishEvent(any());
    }

    @Test
    void process_clusteringDisabled_publishesLocally() {
        when(clusterService.isClusteringEnabled()).thenReturn(false);

        processor.process(event);

        verify(eventService).publishEvent(any());
        verify(easyEventTaskScheduler, never()).schedule(any());
    }

    // ── processSynchronously ──────────────────────────────────────────────

    @Test
    void processSynchronously_nullEvent_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> processor.processSynchronously(null));
    }

    @Test
    void processSynchronously_success_processesLocalEvent() throws Exception {
        when(clusterService.isClusteringEnabled()).thenReturn(false);
        doNothing().when(easyLocalEventProcessor).process(localEvent);

        processor.processSynchronously(event);

        verify(easyLocalEventProcessor).process(localEvent);
        verify(eventService, never()).publishEvent(any());
    }

    @Test
    void processSynchronously_validationException_logsAndRethrows() throws Exception {
        ValidationException ex = new ValidationException("invalid");
        doThrow(ex).when(easyLocalEventProcessor).process(localEvent);
        when(clusterService.isClusteringEnabled()).thenReturn(false);

        assertThrows(ValidationException.class, () -> processor.processSynchronously(event));

        verify(easyLogger).logStart(localEvent, EasyExtensionTaskType.VALIDATION);
        verify(easyLogger).logError(localEvent, EasyExtensionTaskType.VALIDATION, ex);
        verify(easyLogger).logEnd(localEvent, EasyExtensionTaskType.VALIDATION);
    }

    @Test
    void processSynchronously_genericException_logsError() throws Exception {
        doThrow(new RuntimeException("boom")).when(easyLocalEventProcessor).process(localEvent);
        when(clusterService.isClusteringEnabled()).thenReturn(false);

        processor.processSynchronously(event);

        verify(easyLogger).logStart(localEvent, EasyExtensionTaskType.GENERIC);
        verify(easyLogger).logError(eq(localEvent), eq(EasyExtensionTaskType.GENERIC), any(RuntimeException.class));
        verify(easyLogger).logEnd(localEvent, EasyExtensionTaskType.GENERIC);
    }

    @Test
    void processSynchronously_failedRepositoryUpdate_isLoggedAndThrownWithItsReason() throws Exception {
        final EasyCoreException failure = new EasyCoreException("Failed to process local event.", new EasyCoreException("no such branch"));
        when(event.getType()).thenReturn(EasyEventTypeEnum.UPDATE_REPOSITORY);
        when(clusterService.isClusteringEnabled()).thenReturn(true);
        doThrow(failure).when(easyLocalEventProcessor).process(localEvent);

        final EasySystemException thrown = assertThrows(EasySystemException.class, () -> processor.processSynchronously(event));

        assertEquals("no such branch", thrown.getMessage());
        verify(easyLogger).logError(localEvent, EasyExtensionTaskType.GENERIC, failure);
        verify(eventService, never()).publishEvent(any());
    }

    @Test
    void processSynchronously_nonStartupAndClusterEnabled_publishesToRemainingNodes() throws Exception {
        when(clusterService.isClusteringEnabled()).thenReturn(true);
        when(event.getStartup()).thenReturn(false);
        doNothing().when(easyLocalEventProcessor).process(localEvent);

        processor.processSynchronously(event);

        // publishOnRemainingNodes publishes an event with localNodeOnly=false
        verify(eventService).publishEvent(any());
    }

    @Test
    void processSynchronously_startupEvent_doesNotPublishToRemainingNodes() throws Exception {
        when(clusterService.isClusteringEnabled()).thenReturn(true);
        when(event.getStartup()).thenReturn(true);
        doNothing().when(easyLocalEventProcessor).process(localEvent);

        processor.processSynchronously(event);

        verify(eventService, never()).publishEvent(any());
    }

    // ── scheduleForClusterProcessing ──────────────────────────────────────

    @Test
    void scheduleForClusterProcessing_delegatesToScheduler() {
        processor.scheduleForClusterProcessing(event);

        verify(easyEventTaskScheduler).schedule(event);
    }

    // ── publishLocally ────────────────────────────────────────────────────

    @Test
    void publishLocally_publishesEventWithLocalNodeOnly() {
        processor.publishLocally(event);

        verify(eventService).publishEvent(argThat(e -> {
            var ext = (com.sap.cx.boosters.easy.core.event.EasyExtensionEvent) e;
            return ext.isLocalNodeOnly();
        }));
    }

    // ── publishOnRemainingNodes ───────────────────────────────────────────

    @Test
    void publishOnRemainingNodes_publishesEventWithoutLocalNodeOnly() {
        processor.publishOnRemainingNodes(event);

        verify(eventService).publishEvent(argThat(e -> {
            var ext = (com.sap.cx.boosters.easy.core.event.EasyExtensionEvent) e;
            return !ext.isLocalNodeOnly();
        }));
    }

    @Test
    void publishOnRemainingNodes_failedInstallation_isNotPublished() {
        when(event.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        // The failure is only known after the event is read again
        doAnswer(call -> when(event.getStatus()).thenReturn(EasyEventStatusType.FAILED)).when(modelService).refresh(event);

        processor.publishOnRemainingNodes(event);

        verify(eventService, never()).publishEvent(any());
    }

    @Test
    void publishOnRemainingNodes_installationThatWaitsForOtherNodes_isPublished() {
        when(event.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        when(event.getStatus()).thenReturn(EasyEventStatusType.RUNNING);

        processor.publishOnRemainingNodes(event);

        verify(eventService).publishEvent(any());
    }

    @ParameterizedTest
    @EnumSource(value = EasyEventTypeEnum.class, names = {"REINSTALL_EXTENSION", "UNINSTALL_EXTENSION", "UPDATE_REPOSITORY"})
    void publishOnRemainingNodes_otherFailedEvents_arePublished(final EasyEventTypeEnum type) {
        when(event.getType()).thenReturn(type);
        when(event.getStatus()).thenReturn(EasyEventStatusType.FAILED);

        processor.publishOnRemainingNodes(event);

        verify(eventService).publishEvent(any());
    }

    // ── parameterized routing ─────────────────────────────────────────────

    @ParameterizedTest(name = "clustering={0}: process routes correctly")
    @ValueSource(booleans = {true, false})
    void process_clusteringFlag_routesCorrectly(boolean clustering) {
        when(clusterService.isClusteringEnabled()).thenReturn(clustering);

        processor.process(event);

        if (clustering) {
            verify(easyEventTaskScheduler).schedule(event);
            verify(eventService, never()).publishEvent(any());
        } else {
            verify(eventService).publishEvent(any());
            verify(easyEventTaskScheduler, never()).schedule(any());
        }
    }
}


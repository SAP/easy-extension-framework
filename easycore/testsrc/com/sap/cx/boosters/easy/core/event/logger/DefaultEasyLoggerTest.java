/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event.logger;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.logger.impl.DefaultEasyLogger;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
class DefaultEasyLoggerTest {

    @InjectMocks
    private DefaultEasyLogger logger;

    @Mock private EventService eventService;
    @Mock private ClusterService clusterService;
    @Mock private EasyLocalEventModel localEvent;

    @BeforeEach
    void setUp() throws Exception {
        logger = new DefaultEasyLogger();
        MockitoAnnotations.openMocks(this).close();
        when(localEvent.getCode()).thenReturn("EVT-001-0");
        when(clusterService.isClusteringEnabled()).thenReturn(false);
    }

    // ── null localEvent guard ─────────────────────────────────────────────

    @Test
    void logStart_nullLocalEvent_doesNotPublish() {
        logger.logStart(null, EasyExtensionTaskType.EXTENSIONCOPY);
        verifyNoInteractions(eventService);
    }

    @Test
    void logMessage_nullLocalEvent_doesNotPublish() {
        logger.logMessage(null, EasyExtensionTaskType.EXTENSIONCOPY, "msg");
        verifyNoInteractions(eventService);
    }

    @Test
    void logWarning_string_nullLocalEvent_doesNotPublish() {
        logger.logWarning(null, EasyExtensionTaskType.EXTENSIONCOPY, "warn");
        verifyNoInteractions(eventService);
    }

    @Test
    void logWarning_throwable_nullLocalEvent_doesNotPublish() {
        logger.logWarning(null, EasyExtensionTaskType.EXTENSIONCOPY, new RuntimeException());
        verifyNoInteractions(eventService);
    }

    @Test
    void logError_nullLocalEvent_doesNotPublish() {
        logger.logError(null, EasyExtensionTaskType.EXTENSIONCOPY, new RuntimeException());
        verifyNoInteractions(eventService);
    }

    @Test
    void logEnd_nullLocalEvent_doesNotPublish() {
        logger.logEnd(null, EasyExtensionTaskType.EXTENSIONCOPY);
        verifyNoInteractions(eventService);
    }

    // ── logStart ──────────────────────────────────────────────────────────

    @Test
    void logStart_nonCluster_publishesEventWithStartMessage() {
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logStart(localEvent, EasyExtensionTaskType.EXTENSIONCOPY);

        verify(eventService).publishEvent(captor.capture());
        EasyLogEvent published = captor.getValue();
        assertEquals("EVT-001-0", published.getEventId());
        assertEquals(EasyExtensionTaskType.EXTENSIONCOPY, published.getTask());
        assertTrue(published.getMessage().contains("Starting"));
    }

    @Test
    void logStart_clusterEnabled_includesClusterNodeInMessage() {
        when(clusterService.isClusteringEnabled()).thenReturn(true);
        when(clusterService.getClusterId()).thenReturn(42);
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logStart(localEvent, EasyExtensionTaskType.EXTENSIONCOPY);

        verify(eventService).publishEvent(captor.capture());
        assertTrue(captor.getValue().getMessage().contains("42"));
    }

    // ── logMessage ────────────────────────────────────────────────────────

    @ParameterizedTest(name = "logMessage sets task type {0}")
    @EnumSource(value = EasyExtensionTaskType.class, names = {"EXTENSIONCOPY", "LOADBEANS", "LOADPROPERTIES", "IMPEXIMPORT", "VALIDATION"})
    void logMessage_setsCorrectTaskTypeAndMessage(EasyExtensionTaskType taskType) {
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logMessage(localEvent, taskType, "test-message");

        verify(eventService).publishEvent(captor.capture());
        EasyLogEvent event = captor.getValue();
        assertEquals(taskType, event.getTask());
        assertEquals("test-message", event.getMessage());
        assertEquals("EVT-001-0", event.getEventId());
    }

    // ── logWarning (String) ───────────────────────────────────────────────

    @Test
    void logWarning_string_publishesEventWithWarning() {
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logWarning(localEvent, EasyExtensionTaskType.IMPEXIMPORT, "something warned");

        verify(eventService).publishEvent(captor.capture());
        EasyLogEvent event = captor.getValue();
        assertEquals("something warned", event.getWarning());
        assertEquals(EasyExtensionTaskType.IMPEXIMPORT, event.getTask());
    }

    // ── logWarning (Throwable) ────────────────────────────────────────────

    @Test
    void logWarning_throwable_setsWarningStatusAndException() {
        RuntimeException ex = new RuntimeException("warn-ex");
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logWarning(localEvent, EasyExtensionTaskType.IMPEXIMPORT, ex);

        verify(eventService).publishEvent(captor.capture());
        EasyLogEvent event = captor.getValue();
        assertEquals(EasyEventStatusType.WARNING, event.getTaskStatus());
        assertEquals(ex, event.getException());
    }

    // ── logError ──────────────────────────────────────────────────────────

    @Test
    void logError_setsFailedStatusAndException() {
        RuntimeException ex = new RuntimeException("error");
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logError(localEvent, EasyExtensionTaskType.VALIDATION, ex);

        verify(eventService).publishEvent(captor.capture());
        EasyLogEvent event = captor.getValue();
        assertEquals(EasyEventStatusType.FAILED, event.getTaskStatus());
        assertEquals(ex, event.getException());
    }

    // ── logEnd ────────────────────────────────────────────────────────────

    @Test
    void logEnd_nonCluster_publishesEventWithSuccessStatusAndEndMessage() {
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logEnd(localEvent, EasyExtensionTaskType.LOADBEANS);

        verify(eventService).publishEvent(captor.capture());
        EasyLogEvent event = captor.getValue();
        assertEquals(EasyEventStatusType.SUCCESS, event.getTaskStatus());
        assertTrue(event.getMessage().contains("Processed"));
    }

    @Test
    void logEnd_clusterEnabled_includesClusterNodeInMessage() {
        when(clusterService.isClusteringEnabled()).thenReturn(true);
        when(clusterService.getClusterId()).thenReturn(7);
        ArgumentCaptor<EasyLogEvent> captor = ArgumentCaptor.forClass(EasyLogEvent.class);

        logger.logEnd(localEvent, EasyExtensionTaskType.LOADBEANS);

        verify(eventService).publishEvent(captor.capture());
        assertTrue(captor.getValue().getMessage().contains("7"));
    }
}


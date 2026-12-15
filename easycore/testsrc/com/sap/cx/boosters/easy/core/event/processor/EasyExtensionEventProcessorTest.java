package com.sap.cx.boosters.easy.core.event.processor;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.processor.impl.DefaultEasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultEasyEventProcessor Tests")
class EasyExtensionEventProcessorTest {

    @InjectMocks
    private DefaultEasyEventProcessor easyExtensionEventProcessor;

    @Mock
    private ClusterService clusterService;

    @Mock
    private EventService eventService;

    @Mock
    private EasyEventTaskScheduler easyEventTaskScheduler;

    // -------------------------------------------------------------------------
    // Null / guard tests
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("process(null) throws IllegalArgumentException")
    void processNullEvent() {
        assertThrows(IllegalArgumentException.class, () -> easyExtensionEventProcessor.process(null));
    }

    // -------------------------------------------------------------------------
    // Local processing (clustering disabled) — parameterized over all event types
    // -------------------------------------------------------------------------

    @ParameterizedTest(name = "process({0}) locally publishes an EasyExtensionEvent via EventService")
    @EnumSource(EasyEventTypeEnum.class)
    @DisplayName("When clustering is disabled, process() publishes event locally for all event types")
    void processEventLocally(final EasyEventTypeEnum eventType) {
        final EasyEventModel event = mock(EasyEventModel.class);
        doReturn(false).when(clusterService).isClusteringEnabled();

        easyExtensionEventProcessor.process(event);

        verify(eventService, times(1)).publishEvent(any(EasyExtensionEvent.class));
        verify(easyEventTaskScheduler, never()).schedule(any());
    }

    // -------------------------------------------------------------------------
    // Cluster processing (clustering enabled) — parameterized over all event types
    // -------------------------------------------------------------------------

    @ParameterizedTest(name = "process({0}) in cluster schedules event via EasyEventTaskScheduler")
    @EnumSource(EasyEventTypeEnum.class)
    @DisplayName("When clustering is enabled, process() schedules event for cluster processing for all event types")
    void processEventInCluster(final EasyEventTypeEnum eventType) {
        final EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(clusterService).isClusteringEnabled();

        easyExtensionEventProcessor.process(event);

        verify(easyEventTaskScheduler, times(1)).schedule(event);
        verify(eventService, never()).publishEvent(any());
    }

    // -------------------------------------------------------------------------
    // publishLocally — directly tests the method (bypasses clustering check)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("publishLocally() publishes exactly one EasyExtensionEvent via EventService")
    void publishLocallyPublishesEvent() {
        final EasyEventModel event = mock(EasyEventModel.class);

        easyExtensionEventProcessor.publishLocally(event);

        verify(eventService, times(1)).publishEvent(any(EasyExtensionEvent.class));
        verify(easyEventTaskScheduler, never()).schedule(any());
    }

    // -------------------------------------------------------------------------
    // scheduleForClusterProcessing — directly tests the method
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("scheduleForClusterProcessing() delegates to EasyEventTaskScheduler")
    void scheduleForClusterProcessingDelegatesToScheduler() {
        final EasyEventModel event = mock(EasyEventModel.class);

        easyExtensionEventProcessor.scheduleForClusterProcessing(event);

        verify(easyEventTaskScheduler, times(1)).schedule(event);
        verify(eventService, never()).publishEvent(any());
    }

    // -------------------------------------------------------------------------
    // publishOnRemainingNodes — directly tests the method
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("publishOnRemainingNodes() publishes exactly one EasyExtensionEvent via EventService")
    void publishOnRemainingNodesPublishesEvent() {
        final EasyEventModel event = mock(EasyEventModel.class);

        easyExtensionEventProcessor.publishOnRemainingNodes(event);

        verify(eventService, times(1)).publishEvent(any(EasyExtensionEvent.class));
        verify(easyEventTaskScheduler, never()).schedule(any());
    }

}

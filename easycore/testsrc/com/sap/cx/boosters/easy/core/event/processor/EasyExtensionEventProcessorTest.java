package com.sap.cx.boosters.easy.core.event.processor;

import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.processor.impl.DefaultEasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyExtensionEventProcessorTest {

    @InjectMocks
    private EasyEventProcessor easyExtensionEventProcessor;

    @Mock
    private ClusterService clusterService;

    @Mock
    private EventService eventService;

    @Mock
    private EasyEventTaskScheduler easyEventTaskScheduler;

    @Before
    public void setUp() throws Exception {
        easyExtensionEventProcessor = new DefaultEasyEventProcessor();
        openMocks(this).close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void processNullEvent() {
        easyExtensionEventProcessor.process(null);
    }

    @Test
    public void processLocally() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
        verify(eventService, atMostOnce()).publishEvent(any(EasyExtensionEvent.class));
    }

    @Test
    public void processInCluster() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }
}
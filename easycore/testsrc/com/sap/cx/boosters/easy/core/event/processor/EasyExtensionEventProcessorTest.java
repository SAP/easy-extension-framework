package com.sap.cx.boosters.easy.core.event.processor;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.processor.impl.DefaultEasyEventProcessor;
import com.sap.cx.boosters.easy.core.event.task.scheduler.EasyEventTaskScheduler;
import com.sap.cx.boosters.easy.core.event.validation.EasyEventValidator;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import javax.validation.ValidationException;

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

    @Mock
    private EasyEventValidator easyExtensionEventValidator;

    @Mock
    private EasyEventValidator easyRepositoryEventValidator;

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
    public void processUpdateRepositoryLocally() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();
        doNothing().when(easyRepositoryEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
        verify(eventService, atMostOnce()).publishEvent(any(EasyExtensionEvent.class));
    }

    @Test(expected = ValidationException.class)
    public void processUpdateRepositoryLocallyValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();
        doThrow(ValidationException.class).when(easyRepositoryEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
    }

    @Test
    public void processInstallExtensionLocally() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doNothing().when(easyExtensionEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
        verify(eventService, atMostOnce()).publishEvent(any(EasyExtensionEvent.class));
    }

    @Test(expected = ValidationException.class)
    public void processInstallExtensionLocallyValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doThrow(ValidationException.class).when(easyExtensionEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
    }

    @Test
    public void processReInstallExtensionLocally() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();
        doNothing().when(easyExtensionEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
        verify(eventService, atMostOnce()).publishEvent(any(EasyExtensionEvent.class));
    }

    @Test(expected = ValidationException.class)
    public void processReInstallExtensionLocallyValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();
        doThrow(ValidationException.class).when(easyExtensionEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
        verify(eventService, atMostOnce()).publishEvent(any(EasyExtensionEvent.class));
    }

    @Test
    public void processUnInstallExtensionLocally() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
        doNothing().when(easyExtensionEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
        verify(eventService, atMostOnce()).publishEvent(any(EasyExtensionEvent.class));
    }

    @Test(expected = ValidationException.class)
    public void processUnInstallExtensionLocallyValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
        doThrow(ValidationException.class).when(easyExtensionEventValidator).validate(event);
        doReturn(false).when(clusterService).isClusteringEnabled();
        doNothing().when(eventService).publishEvent(any());
        easyExtensionEventProcessor.process(event);
        verify(eventService, atMostOnce()).publishEvent(any(EasyExtensionEvent.class));
    }

    @Test
    public void processUpdateRepositoryInCluster() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();
        doNothing().when(easyRepositoryEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }

    @Test(expected = ValidationException.class)
    public void processUpdateRepositoryInClusterValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();
        doThrow(ValidationException.class).when(easyRepositoryEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }

    @Test
    public void processInstallExtensionInCluster() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doNothing().when(easyExtensionEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }

    @Test(expected = ValidationException.class)
    public void processInstallExtensionInClusterValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doThrow(ValidationException.class).when(easyExtensionEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }

    @Test
    public void processReInstallExtensionInCluster() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();
        doNothing().when(easyExtensionEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }

    @Test(expected = ValidationException.class)
    public void processReInstallExtensionInClusterValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();
        doThrow(ValidationException.class).when(easyExtensionEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }

    @Test
    public void processUnInstallExtensionInCluster() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
        doNothing().when(easyExtensionEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }

    @Test(expected = ValidationException.class)
    public void processUnInstallExtensionInClusterValidationFailed() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
        doThrow(ValidationException.class).when(easyExtensionEventValidator).validate(event);
        doReturn(true).when(clusterService).isClusteringEnabled();
        doNothing().when(easyEventTaskScheduler).schedule(any());
        easyExtensionEventProcessor.process(event);
        verify(easyEventTaskScheduler, atMostOnce()).schedule(event);
    }
}
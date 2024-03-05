package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.event.configurer.EasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.impl.DefaultEasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.exceptions.ModelCreationException;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyLocalEventServiceTest {

    @InjectMocks
    private EasyLocalEventService easyLocalEventService;

    @Mock
    private ModelService modelService;

    @Mock
    private EasyLocalEventConfigurer easyLocalEventConfigurer;

    @Before
    public void setUp() throws Exception {
        easyLocalEventService = new DefaultEasyLocalEventService();
        openMocks(this).close();
    }

    @Test
    public void createEventNullGlobalEvent() {
        assertThrows(IllegalArgumentException.class, () -> easyLocalEventService.createEvent(null));
    }

    @Test
    public void createEventModelCreationError() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        doThrow(ModelCreationException.class).when(modelService).create(EasyLocalEventModel.class);
        assertThrows(ModelCreationException.class, () -> easyLocalEventService.createEvent(globalEvent));
    }

    @Test
    public void createEventConfigurationUnsupportedOperation() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(modelService).create(EasyLocalEventModel.class);
        doThrow(UnsupportedOperationException.class).when(easyLocalEventConfigurer).configure(localEvent);
        assertThrows(UnsupportedOperationException.class, () -> easyLocalEventService.createEvent(globalEvent));
    }

    @Test
    public void createEventConfigurationIllegalArgument() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(modelService).create(EasyLocalEventModel.class);
        doThrow(IllegalArgumentException.class).when(easyLocalEventConfigurer).configure(localEvent);
        assertThrows(IllegalArgumentException.class, () -> easyLocalEventService.createEvent(globalEvent));
    }

    @Test
    public void createEvent() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(modelService).create(EasyLocalEventModel.class);
        doNothing().when(easyLocalEventConfigurer).configure(localEvent);
        assertEquals(localEvent, easyLocalEventService.createEvent(globalEvent));
        verify(localEvent, atMostOnce()).setGlobalEvent(globalEvent);
        verify(localEvent, atMostOnce()).setStart(any(Date.class));
        verify(easyLocalEventConfigurer, atMostOnce()).configure(localEvent);
    }
}

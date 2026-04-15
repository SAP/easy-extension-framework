package com.sap.cx.boosters.easy.core.event.service;

import com.sap.cx.boosters.easy.core.event.configurer.EasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.event.service.impl.DefaultEasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.exceptions.ModelCreationException;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultEasyLocalEventService Tests")
class EasyLocalEventServiceTest {

    @InjectMocks
    private DefaultEasyLocalEventService easyLocalEventService;

    @Mock
    private ModelService modelService;

    @Mock
    private EasyLocalEventConfigurer easyLocalEventConfigurer;

    // =========================================================================
    // createEvent — null guard
    // =========================================================================

    @Test
    @DisplayName("createEvent(null) throws IllegalArgumentException")
    void createEventNullGlobalEvent() {
        assertThrows(IllegalArgumentException.class, () -> easyLocalEventService.createEvent(null));
    }

    // =========================================================================
    // createEvent — exception propagation
    // Parameterized: configurer (or model creation) throws X → X propagates
    // =========================================================================

    static Stream<Class<? extends RuntimeException>> configurerExceptions() {
        return Stream.of(
                ModelCreationException.class,
                UnsupportedOperationException.class,
                IllegalArgumentException.class
        );
    }

    @Test
    @DisplayName("createEvent propagates ModelCreationException thrown by modelService.create()")
    void createEventModelCreationError() {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        doThrow(ModelCreationException.class).when(modelService).create(EasyLocalEventModel.class);

        assertThrows(ModelCreationException.class, () -> easyLocalEventService.createEvent(globalEvent));
    }

    @ParameterizedTest(name = "createEvent propagates {0} thrown by easyLocalEventConfigurer.configure()")
    @MethodSource("configurerExceptions")
    @DisplayName("createEvent propagates any RuntimeException thrown by easyLocalEventConfigurer.configure()")
    void createEventConfigurationExceptionPropagates(final Class<? extends RuntimeException> exceptionType) {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(modelService).create(EasyLocalEventModel.class);
        doThrow(exceptionType).when(easyLocalEventConfigurer).configure(localEvent);

        assertThrows(exceptionType, () -> easyLocalEventService.createEvent(globalEvent));

        // configurer failed — save and refresh on localEvent must NOT have been called
        verify(modelService, never()).save(localEvent);
        verify(modelService, never()).refresh(localEvent);
    }

    // =========================================================================
    // createEvent — happy path
    // =========================================================================

    @Test
    @DisplayName("createEvent creates, configures, saves and refreshes the local event, then returns it")
    void createEvent() {
        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        doReturn(localEvent).when(modelService).create(EasyLocalEventModel.class);

        final EasyLocalEventModel result = easyLocalEventService.createEvent(globalEvent);

        assertEquals(localEvent, result);

        // global event is refreshed first
        verify(modelService, times(1)).refresh(globalEvent);
        // local event fields are set
        verify(localEvent, times(1)).setGlobalEvent(globalEvent);
        verify(localEvent, times(1)).setStart(any(Date.class));
        // configurer is called
        verify(easyLocalEventConfigurer, times(1)).configure(localEvent);
        // local event is saved then refreshed
        verify(modelService, times(1)).save(localEvent);
        verify(modelService, times(1)).refresh(localEvent);
    }
}



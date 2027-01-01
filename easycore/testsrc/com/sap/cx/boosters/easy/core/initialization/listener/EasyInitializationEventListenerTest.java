/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.initialization.listener;

import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.startup.EasyStartupLoader;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.event.events.AfterInitializationEndEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@UnitTest
class EasyInitializationEventListenerTest {

    private final EventService eventService = mock(EventService.class);
    private final EasyStartupLoader easyStartupLoader = mock(EasyStartupLoader.class);
    private final EasyInitializationEventListener listener = new EasyInitializationEventListener();

    @BeforeEach
    void setUp() {
        listener.setEventService(eventService);
        listener.setEasyStartupLoader(easyStartupLoader);
    }

    @Test
    void aServerLoadsTheExtensionsAgain() {
        when(easyStartupLoader.isInServer()).thenReturn(true);

        listener.onEvent(new AfterInitializationEndEvent());

        verify(eventService).publishEvent(any(EasyStartupEvent.class));
    }

    /** The task ends while they are being loaded, and their events stay on RUNNING. */
    @Test
    void anAntTaskDoesNotLoadThem() {
        listener.onEvent(new AfterInitializationEndEvent());

        verifyNoInteractions(eventService);
    }
}

package com.sap.cx.boosters.easy.core.initialization.listener;

import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.event.events.AfterInitializationEndEvent;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;

public class EasyInitializationEventListener extends AbstractEventListener<AfterInitializationEndEvent> {

    private EventService eventService;

    @Override
    protected void onEvent(AfterInitializationEndEvent event) {

        eventService.publishEvent(new EasyStartupEvent());

    }

    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }
}

package com.sap.cx.boosters.easy.core.initialization.listener;

import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.startup.EasyStartupLoader;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.event.events.AfterInitializationEndEvent;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyInitializationEventListener extends AbstractEventListener<AfterInitializationEndEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyInitializationEventListener.class);

    private EventService eventService;

    private EasyStartupLoader easyStartupLoader;

    @Override
    protected void onEvent(final AfterInitializationEndEvent event) {
        if (easyStartupLoader.isInServer()) {
            eventService.publishEvent(new EasyStartupEvent());
        } else {
            LOG.info("Easy extensions are not loaded after the initialization or update, because this is not a server. They are loaded at its next start.");
        }
    }

    public void setEasyStartupLoader(final EasyStartupLoader easyStartupLoader) {
        this.easyStartupLoader = easyStartupLoader;
    }

    public void setEventService(final EventService eventService) {
        this.eventService = eventService;
    }
}

package com.sap.cx.boosters.easy.core.initializer;

import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import de.hybris.platform.servicelayer.event.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;

public class EasyStartupListener implements ApplicationListener<ContextRefreshedEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyStartupListener.class);

    private EasyInstaller easyInstaller;

    private EventService eventService;

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        LOG.info("Re-installing previously installed easy extensions.");
        easyInstaller.reinstallOnStartup();
        LOG.info("Re-installed previously installed easy extensions.");
        LOG.info("Submitting startup installation event on other nodes.");
        eventService.publishEvent(new EasyStartupEvent());
        LOG.info("Submitted startup installation event on other nodes.");
    }

    public void setEasyInstaller(EasyInstaller easyInstaller) {
        this.easyInstaller = easyInstaller;
    }

    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }
}

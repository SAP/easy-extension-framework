/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.service.impl;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.impl.DefaultEasyExtensionService;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import de.hybris.platform.servicelayer.event.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

/**
 * The type Backoffice easy extension service.
 */
public class BackofficeEasyExtensionService extends DefaultEasyExtensionService {

    private static final Logger LOG = LoggerFactory.getLogger(BackofficeEasyExtensionService.class);

    private static final String EASY_BACKOFFICE_CONFIG_DIR = "backoffice";

    private EventService eventService;

    @Override
    protected void initExtension(EasyExtension easyExtension, final EasyExtensionReloadParameters reloadParameters) throws EasyCoreException {
        super.initExtension(easyExtension, reloadParameters);
        initBackofficeConfigUpdate(easyExtension);
    }

    private void initBackofficeConfigUpdate(EasyExtension easyExtension) {
        LOG.info("Initializing backoffice configuration update for extension '{}'", easyExtension.getName());
        var backofficeDirectory = Paths.get(easyExtension.getPath(), EASY_BACKOFFICE_CONFIG_DIR);

        if (!Files.exists(backofficeDirectory)) {
            LOG.info("No backoffice directory exists in the easy extension to update backoffice configuration ...");
            return;
        }
        LOG.info("backoffice directory exists in easy extension '{}'", easyExtension.getName());
        try (Stream<Path> pathStream = Files.list(backofficeDirectory)) {
            pathStream.filter(path -> !Files.isDirectory(path)).filter(path -> path.getFileName().toString().endsWith("-backoffice-config.xml")).forEach(path -> {
                LOG.info("Submitting backoffice configuration update for backoffice configuration '{}'", path);
                var configUpdateEvent = new BackofficeConfigurationUpdateEvent();
                configUpdateEvent.setConfigurationPath(path.toString());
                configUpdateEvent.setEasyExtensionId(easyExtension.getId());
                eventService.publishEvent(configUpdateEvent);
            });
        } catch (IOException e) {
            LOG.error("Error occurred while processing backoffice configuration update for easy extension '{}'", easyExtension.getName(), e);
        }
        LOG.info("Backoffice configuration update for extension '{}' completed.", easyExtension.getName());
    }

    /**
     * Sets event service.
     *
     * @param eventService the event service
     */
    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }
}

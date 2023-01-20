/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.service.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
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
public class EasyExtensionBackofficeConfigUpdateTask extends AbstractEasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionBackofficeConfigUpdateTask.class);

    private static final String EASY_BACKOFFICE_CONFIG_DIR = "backoffice";

    private EventService eventService;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension,
                                               final EasyExtensionActionParameters parameters) throws EasyCoreException {
        return initBackofficeConfigUpdate(easyExtension);
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return !parameters.isStartup();
    }

    private EasyExtensionTaskResult initBackofficeConfigUpdate(EasyExtension easyExtension) throws EasyCoreException {
        LOG.info("Executing backoffice configuration update task for extension '{}' and repository '{}'",
                easyExtension.getId(), easyExtension.getRepoCode());
        LOG.debug("Initializing backoffice configuration update for extension '{}'", easyExtension.getName());
        var backofficeDirectory = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension),
                EASY_BACKOFFICE_CONFIG_DIR);

        if (!Files.exists(backofficeDirectory)) {
            LOG.debug("No backoffice directory exists in the easy extension to update backoffice configuration ...");
            return EasyExtensionTaskResult.SUCCESS;
        }
        LOG.debug("backoffice directory exists in easy extension '{}'", easyExtension.getName());
        try (Stream<Path> pathStream = Files.list(backofficeDirectory)) {
            pathStream.filter(path -> !Files.isDirectory(path)).filter(path -> path.getFileName().toString().endsWith("-backoffice-config.xml")).forEach(path -> {
                LOG.debug("Submitting backoffice configuration update for backoffice configuration '{}'", path);
                var configUpdateEvent = new BackofficeConfigurationUpdateEvent();
                configUpdateEvent.setConfigurationPath(path.toString());
                configUpdateEvent.setEasyExtensionId(easyExtension.getId());
                eventService.publishEvent(configUpdateEvent);
            });
        } catch (IOException e) {
            LOG.error("Error occurred while processing backoffice configuration update for easy extension '{}'", easyExtension.getName(), e);
            throw new EasyCoreException("Error occurred while updating backoffice configuraitons", e);
        }
        LOG.debug("Backoffice configuration update for extension '{}' completed.", easyExtension.getName());
        LOG.info("Executed backoffice configuration update task for extension '{}' and repository '{}'",
                easyExtension.getId(), easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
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

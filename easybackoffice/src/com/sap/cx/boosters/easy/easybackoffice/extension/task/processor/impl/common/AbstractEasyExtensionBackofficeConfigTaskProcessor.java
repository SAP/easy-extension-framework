/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.common;

import com.hybris.backoffice.constants.BackofficeConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.BackofficeEasyExtensionTaskUtil;
import de.hybris.platform.hac.facade.HacExtensionsFacade;
import de.hybris.platform.servicelayer.event.EventService;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Abstract base processor for backoffice configuration tasks.
 * Processes tasks only when backoffice context is available on the current node.
 */
public abstract class AbstractEasyExtensionBackofficeConfigTaskProcessor extends AbstractEasyExtensionTaskProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(AbstractEasyExtensionBackofficeConfigTaskProcessor.class);

    protected EventService eventService;

    protected BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil;

    protected abstract void processTaskForBackoffice(EasyExtensionTaskModel task);

    @Override
    public void processTask(EasyExtensionTaskModel task) {
        if (backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()) {
            processTaskForBackoffice(task);
        } else {
            LOG.info("Backoffice is disabled on this service node, skipping backoffice config task.");
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "Backoffice is disabled on this service.");
        }
    }

    protected void initBackofficeConfigUpdate(EasyExtensionTaskModel task, EasyExtensionModel extension) {
        EasyRepositoryModel repository = extension.getRepository();
        final String extensionId = extension.getId();
        final String repositoryCode = repository.getCode();
        LOG.info("Executing backoffice configuration update task for extension '{}' and repository '{}'", extensionId, repositoryCode);
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(),
                String.format("Executing backoffice configuration update task for extension '%s' and repository '%s'", extensionId, repositoryCode));

        var backofficeDirectory = getBackofficeDirectory(task, extension);

        if (!Files.exists(backofficeDirectory)) {
            LOG.debug("No backoffice directory found for extension '{}', skipping configuration update.", extension.getName());
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(),
                    "No backoffice directory exists in the easy extension to update backoffice configuration. Skipping...");
            return;
        }

        LOG.debug("Backoffice directory found for extension '{}'", extension.getName());
        try (Stream<Path> pathStream = Files.list(backofficeDirectory)) {
            pathStream
                    .filter(path -> !Files.isDirectory(path))
                    .filter(path -> path.getFileName().toString().endsWith("-backoffice-config.xml"))
                    .forEach(path -> {
                        LOG.debug("Submitting backoffice configuration update for '{}'", path);
                        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(),
                                String.format("Submitting backoffice configuration update for backoffice configuration '%s'", path));

                        var configUpdateEvent = new BackofficeConfigurationUpdateEvent();
                        configUpdateEvent.setConfigurationPath(path.toString());
                        if (BooleanUtils.isTrue(task.getLocalEvent().getGlobalEvent().getStartup())) {
                            configUpdateEvent.setEventType(BackofficeConfigurationEventType.LOAD_LABELS);
                        } else {
                            configUpdateEvent.setEventType(BackofficeConfigurationEventType.UPDATE);
                        }
                        configUpdateEvent.setEasyExtensionId(extensionId);
                        configUpdateEvent.setEasyLocalEventId(task.getLocalEvent().getCode());
                        eventService.publishEvent(configUpdateEvent);
                    });
        } catch (IOException e) {
            getEasyLogger().logError(task.getLocalEvent(), task.getType(), e);
            LOG.error("Error occurred while processing backoffice configuration update for extension '{}'", extension.getName(), e);
            throw new EasyExtensionTaskProcessingException("Error occurred while updating backoffice configurations", e);
        }

        LOG.info("Executed backoffice configuration update task for extension '{}' and repository '{}'", extensionId, repositoryCode);
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(),
                String.format("Backoffice configuration update for extension '%s' completed.", extension.getName()));
    }

    protected Path getBackofficeDirectory(final EasyExtensionTaskModel task, final EasyExtensionModel extension) {
        String extensionDirectory;
        if (!Objects.equals(getExtension(task), extension)) {
            // Not the extension of the event, for example the others that stay after an uninstallation
            extensionDirectory = getEasyHelper().getInstallationDirectory(extension);
        } else if (getEventType(task) == EasyEventTypeEnum.INSTALL_EXTENSION) {
            extensionDirectory = getEasyHelper().getAvailableVersionDirectory(task.getLocalEvent().getGlobalEvent());
        } else {
            extensionDirectory = getEasyHelper().getInstallationDirectory(task.getLocalEvent().getGlobalEvent());
        }

        return Paths.get(extensionDirectory, extension.getGroovyMainPath().replace("groovy", "resources"), BackofficeConstants.EXTENSIONNAME);
    }



    /**
     * Sets event service.
     *
     * @param eventService the event service
     */
    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }

    /**
     * Checks if backoffice context is available on the current node.
     * @param backofficeEasyExtensionTaskUtil the backofficeEasyExtensionTaskUtil to set
     */
    public void setBackofficeEasyExtensionTaskUtil(BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil) {
        this.backofficeEasyExtensionTaskUtil = backofficeEasyExtensionTaskUtil;
    }

}

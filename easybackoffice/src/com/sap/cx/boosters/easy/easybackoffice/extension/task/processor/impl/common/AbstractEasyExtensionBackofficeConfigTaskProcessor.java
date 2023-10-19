package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

public abstract class AbstractEasyExtensionBackofficeConfigTaskProcessor extends AbstractEasyExtensionTaskProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(AbstractEasyExtensionBackofficeConfigTaskProcessor.class);

    private static final String EASY_BACKOFFICE_CONFIG_DIR = "backoffice";

    protected EventService eventService;

    protected ConfigurationService configurationService;

    protected void initBackofficeConfigUpdate(EasyExtensionTaskModel task, EasyExtensionModel extension) {
        EasyRepositoryModel repository = extension.getRepository();
        LOG.info("Executing backoffice configuration update task for extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing backoffice configuration update task for extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.debug("Initializing backoffice configuration update for extension '{}'", extension.getName());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Initializing backoffice configuration update for extension '%s'", extension.getName()));
        var backofficeDirectory = Paths.get(getEasyHelper().getInstallationDirectory(extension),
                EASY_BACKOFFICE_CONFIG_DIR);

        if (!Files.exists(backofficeDirectory)) {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "No backoffice directory exists in the easy extension to update backoffice configuration. Skipping...");
            LOG.debug("No backoffice directory exists in the easy extension to update backoffice configuration ...");
            return;
        }
        LOG.debug("backoffice directory exists in easy extension '{}'", extension.getName());
        try (Stream<Path> pathStream = Files.list(backofficeDirectory)) {
            pathStream.filter(path -> !Files.isDirectory(path)).filter(path -> path.getFileName().toString().endsWith("-backoffice-config.xml")).forEach(path -> {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Submitting backoffice configuration update for backoffice configuration '%s'", path));
                LOG.debug("Submitting backoffice configuration update for backoffice configuration '{}'", path);
                var configUpdateEvent = new BackofficeConfigurationUpdateEvent();
                configUpdateEvent.setConfigurationPath(path.toString());
                configUpdateEvent.setEventType(BackofficeConfigurationEventType.UPDATE);
                configUpdateEvent.setEasyExtensionId(extension.getId());
                eventService.publishEvent(configUpdateEvent);
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "Submitted backoffice configuration update for backoffice configuration.");
            });
        } catch (IOException e) {
            getEasyLogger().logError(task.getLocalEvent(), task.getType(), e);
            LOG.debug("Error occurred while processing backoffice configuration update for easy extension '{}'", extension.getName());
            throw new EasyExtensionTaskProcessingException("Error occurred while updating backoffice configurations", e);
        }
        LOG.debug("Backoffice configuration update for extension '{}' completed.", extension.getName());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Backoffice configuration update for extension '%s' completed.", extension.getName()));
        LOG.info("Executed backoffice configuration update task for extension '{}' and repository '{}'",  extension.getId(), repository.getCode());
    }

    /**
     * Sets event service.
     *
     * @param eventService the event service
     */
    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}

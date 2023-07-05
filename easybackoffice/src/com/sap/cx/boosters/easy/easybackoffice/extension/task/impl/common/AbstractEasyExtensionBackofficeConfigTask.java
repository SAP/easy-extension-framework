package com.sap.cx.boosters.easy.easybackoffice.extension.task.impl.common;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

public abstract class AbstractEasyExtensionBackofficeConfigTask extends AbstractEasyExtensionTask {
    private static final Logger LOG = LoggerFactory.getLogger(AbstractEasyExtensionBackofficeConfigTask.class);

    private static final String EASY_BACKOFFICE_CONFIG_DIR = "backoffice";

    protected EventService eventService;

    protected ConfigurationService configurationService;

    protected EasyExtensionTaskResult initBackofficeConfigUpdate(EasyExtension easyExtension, String eventId, EasyEventTask task) throws EasyCoreException {
        LOG.info("Executing backoffice configuration update task for extension '{}' and repository '{}'",
                easyExtension.getId(), easyExtension.getRepoCode());
        LOG.debug("Initializing backoffice configuration update for extension '{}'", easyExtension.getName());
        getEasyEventLogger().logMessage(eventId, task, String.format("Initializing backoffice configuration update for extension '%s'", easyExtension.getName()));
        var backofficeDirectory = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension),
                EASY_BACKOFFICE_CONFIG_DIR);

        if (!Files.exists(backofficeDirectory)) {
            getEasyEventLogger().logMessage(eventId, task, "No backoffice directory exists in the easy extension to update backoffice configuration. Skipping...");
            LOG.debug("No backoffice directory exists in the easy extension to update backoffice configuration ...");
            return EasyExtensionTaskResult.SUCCESS;
        }
        LOG.debug("backoffice directory exists in easy extension '{}'", easyExtension.getName());
        try (Stream<Path> pathStream = Files.list(backofficeDirectory)) {
            pathStream.filter(path -> !Files.isDirectory(path)).filter(path -> path.getFileName().toString().endsWith("-backoffice-config.xml")).forEach(path -> {
                getEasyEventLogger().logMessage(eventId, task, "Submitting backoffice configuration update for backoffice configuration.");
                LOG.debug("Submitting backoffice configuration update for backoffice configuration '{}'", path);
                var configUpdateEvent = new BackofficeConfigurationUpdateEvent();
                configUpdateEvent.setConfigurationPath(path.toString());
                configUpdateEvent.setEventType(BackofficeConfigurationEventType.UPDATE);
                configUpdateEvent.setEasyExtensionId(easyExtension.getId());
                eventService.publishEvent(configUpdateEvent);
                getEasyEventLogger().logMessage(eventId, task, "Submitted backoffice configuration update for backoffice configuration.");
            });
        } catch (IOException e) {
            getEasyEventLogger().logError(eventId, task, e);
            LOG.debug("Error occurred while processing backoffice configuration update for easy extension '{}'", easyExtension.getName());
            throw new EasyCoreException("Error occurred while updating backoffice configurations", e);
        }
        LOG.debug("Backoffice configuration update for extension '{}' completed.", easyExtension.getName());
        getEasyEventLogger().logMessage(eventId, task, String.format("Backoffice configuration update for extension '%s' completed.", easyExtension.getName()));
        LOG.info("Executed backoffice configuration update task for extension '{}' and repository '{}'",
                easyExtension.getId(), easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return !StringUtils.equals("<backoffice>", configurationService.getConfiguration().getString("backoffice.webroot"));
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

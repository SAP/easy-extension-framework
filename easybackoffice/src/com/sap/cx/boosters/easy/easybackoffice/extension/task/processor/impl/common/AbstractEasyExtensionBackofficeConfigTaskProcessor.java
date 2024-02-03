package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.common;

import com.hybris.backoffice.constants.BackofficeConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventStatus;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;

import de.hybris.platform.hac.facade.HacExtensionsFacade;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public abstract class AbstractEasyExtensionBackofficeConfigTaskProcessor extends AbstractEasyExtensionTaskProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(AbstractEasyExtensionBackofficeConfigTaskProcessor.class);

    protected EventService eventService;

    protected ConfigurationService configurationService;
    
    protected HacExtensionsFacade hacExtensionsFacade;

    protected abstract void processTaskForBackoffice(EasyExtensionTaskModel task);
    
    @Override
    public void processTask(EasyExtensionTaskModel task) {
   	 if(isBackofficeContextAvailable()) {
   		 processTaskForBackoffice(task);
   	 } else {
   		 getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "This node has no backoffice extension");
   	 }
    }
    
    protected void initBackofficeConfigUpdate(EasyExtensionTaskModel task, EasyExtensionModel extension) {
        EasyRepositoryModel repository = extension.getRepository();
        LOG.info("Executing backoffice configuration update task for extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing backoffice configuration update task for extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.debug("Initializing backoffice configuration update for extension '{}'", extension.getName());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Initializing backoffice configuration update for extension '%s'", extension.getName()));
        var backofficeDirectory = getBackofficeDirectory(task, extension);

        if (!Files.exists(backofficeDirectory)) {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "No backoffice directory exists in the easy extension to update backoffice configuration. Skipping...");
            LOG.debug("No backoffice directory exists in the easy extension to update backoffice configuration ...");
            return;
        }
        LOG.debug("backoffice directory exists in easy extension '{}'", extension.getName());
        final List<BackofficeConfigurationUpdateEvent> backofficeConfigurationEvents = new ArrayList<>();
        try (Stream<Path> pathStream = Files.list(backofficeDirectory)) {
            pathStream.filter(path -> !Files.isDirectory(path)).filter(path -> path.getFileName().toString().endsWith("-backoffice-config.xml")).forEach(path -> {
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Submitting backoffice configuration update for backoffice configuration '%s'", path));
                LOG.debug("Submitting backoffice configuration update for backoffice configuration '{}'", path);
                
                var configUpdateEvent = new BackofficeConfigurationUpdateEvent();
                configUpdateEvent.setConfigurationPath(path.toString());
                configUpdateEvent.setEventType(BackofficeConfigurationEventType.UPDATE);
                configUpdateEvent.setEasyExtensionId(extension.getId());
                configUpdateEvent.setEasyLocalEventId(task.getLocalEvent().getCode());
                configUpdateEvent.setStatus(BackofficeConfigurationEventStatus.RUNNING);
                backofficeConfigurationEvents.add(configUpdateEvent);
                
                eventService.publishEvent(configUpdateEvent);
            });
        } catch (IOException e) {
            getEasyLogger().logError(task.getLocalEvent(), task.getType(), e);
            LOG.debug("Error occurred while processing backoffice configuration update for easy extension '{}'", extension.getName());
            throw new EasyExtensionTaskProcessingException("Error occurred while updating backoffice configurations", e);
        }
        
        waitForBackofficeConfigurationEvents(task, backofficeConfigurationEvents);
        LOG.debug("Backoffice configuration update for extension '{}' completed.", extension.getName());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Backoffice configuration update for extension '%s' completed.", extension.getName()));
        LOG.info("Executed backoffice configuration update task for extension '{}' and repository '{}'",  extension.getId(), repository.getCode());
    }

    protected Path getBackofficeDirectory(final EasyExtensionTaskModel task, final EasyExtensionModel extension) {
   	 String extensionDirectory;
   	 if(getEventType(task) == EasyEventTypeEnum.INSTALL_EXTENSION){
   		 extensionDirectory = getEasyHelper().getAvailableVersionDirectory(extension);
   	 } else {
   		 extensionDirectory = getEasyHelper().getInstallationDirectory(extension);
   	 }
   	    	 
   	 return Paths.get(extensionDirectory, extension.getGroovyMainPath().replace("groovy", "resources"), BackofficeConstants.EXTENSIONNAME);
    }
    
    protected boolean isBackofficeContextAvailable() {
   	 return hacExtensionsFacade.getTenantSpecificExtensions().stream()
				 .filter(extension -> extension.getName().equals(BackofficeConstants.EXTENSIONNAME)).findFirst()
				 .map(extension -> (Boolean) StringUtils.isNotBlank(hacExtensionsFacade.getWebrootForExtension(extension)))
				 .orElse(Boolean.valueOf(false));
    }
    
    protected void waitForBackofficeConfigurationEvents(final EasyExtensionTaskModel task, final List<BackofficeConfigurationUpdateEvent> backofficeConfigurationEvents) {
   	 final long sleepTime = configurationService.getConfiguration().getLong("easy.backoffice.configupdateevent.sleepinmilis", 2000);
   	 final long maxWaitTime = configurationService.getConfiguration().getLong("easy.backoffice.configupdateevent.maxwaitinmilis", 60000);
   	 
		 boolean hasRunningEvents = backofficeConfigurationEvents.stream().anyMatch(event -> BackofficeConfigurationEventStatus.RUNNING.equals(event.getStatus()));
		 long startTime = System.currentTimeMillis();
		 long totalTimeWaited = 0;
		 
		 while (hasRunningEvents && totalTimeWaited < maxWaitTime) {
	   	 try {
	   		 Thread.sleep(sleepTime);	   		 
	   	 } catch (final InterruptedException e) {
	   		 getEasyLogger().logWarning(task.getLocalEvent(), task.getType(), e);
	   		 Thread.currentThread().interrupt();
	   	 }
	   	 
	   	 hasRunningEvents = backofficeConfigurationEvents.stream().anyMatch(event -> BackofficeConfigurationEventStatus.RUNNING.equals(event.getStatus()));	   	 
			 totalTimeWaited = System.currentTimeMillis() - startTime;
		 }
		 
		 if(backofficeConfigurationEvents.stream().anyMatch(event -> !BackofficeConfigurationEventStatus.SUCCESSFUL.equals(event.getStatus()))) {
			 throw new EasyExtensionTaskProcessingException("Error occurred while updating backoffice configurations");
		 }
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
    
    public void setHacExtensionsFacade(final HacExtensionsFacade hacExtensionsFacade) {
       this.hacExtensionsFacade = hacExtensionsFacade;
   }
}

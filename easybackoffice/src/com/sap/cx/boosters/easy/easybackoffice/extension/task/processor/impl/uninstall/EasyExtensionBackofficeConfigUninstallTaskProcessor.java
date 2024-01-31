/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.uninstall;

import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventStatus;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.common.AbstractEasyExtensionBackofficeConfigTaskProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Objects;

/**
 * The type Backoffice easy extension service.
 */
public class EasyExtensionBackofficeConfigUninstallTaskProcessor extends AbstractEasyExtensionBackofficeConfigTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionBackofficeConfigUninstallTaskProcessor.class);

    private EasyExtensionService easyExtensionService;

    @Override
    protected void processTaskForBackoffice(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing backoffice configuration uninstallation task for extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing backoffice configuration uninstallation task for extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        // Reset Configurations
        var configResetEvent = new BackofficeConfigurationUpdateEvent();
        configResetEvent.setEventType(BackofficeConfigurationEventType.RESET);
        configResetEvent.setEasyLocalEventId(task.getLocalEvent().getCode());
        configResetEvent.setStatus(BackofficeConfigurationEventStatus.RUNNING);
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "Publishing backoffice reset event.");
        eventService.publishEvent(configResetEvent);
        waitForBackofficeConfigurationEvents(task, Arrays.asList(configResetEvent));
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "Backoffice reset event is completed.");

        // Update Configurations for all other installed extensions
        for (EasyExtensionModel ext : easyExtensionService.getInstalledExtensions()) {
            if (!(Objects.equals(ext.getId(), extension.getId()) && Objects.equals(ext.getRepository().getCode(), repository.getCode()))) {
                this.initBackofficeConfigUpdate(task, ext);
            }
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed backoffice configuration uninstallation task for extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.info("Executed backoffice configuration uninstallation task for extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }
}

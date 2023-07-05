/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.extension.task.impl.uninstall;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.impl.common.AbstractEasyExtensionBackofficeConfigTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * The type Backoffice easy extension service.
 */
public class EasyExtensionBackofficeConfigUninstallTask extends AbstractEasyExtensionBackofficeConfigTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionBackofficeConfigUninstallTask.class);

    private EasyExtensionService easyExtensionService;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension,
                                               final EasyExtensionActionParameters parameters) throws EasyCoreException {

        LOG.info("Executing backoffice configuration uninstallation task for extension '{}' and repository '{}'",
                easyExtension.getId(), easyExtension.getRepoCode());
        // Reset Configurations
        var configResetEvent = new BackofficeConfigurationUpdateEvent();
        configResetEvent.setEventType(BackofficeConfigurationEventType.RESET);
        eventService.publishEvent(configResetEvent);

        // Update Configurations for all other installed extensions
        for (EasyExtension extension : easyExtensionService.getInstalledExtensions()) {
            if (!(Objects.equals(extension.getId(), easyExtension.getId()) && Objects.equals(extension.getRepoCode(), easyExtension.getRepoCode()))) {
                this.initBackofficeConfigUpdate(extension, parameters.getLocalEventId(), getTask());
            }
        }
        LOG.info("Executed backoffice configuration uninstallation task for extension '{}' and repository '{}'",
                easyExtension.getId(), easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return parameters.isUninstall() && super.canHandle(parameters);
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.BACKOFFICECONFIGUNINSTALL;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }
}

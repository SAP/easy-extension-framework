/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to update the
 * installation status and installed version information after extension's installation/uninstallation.
 */
public class EasyExtensionVersionUpdateTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    /**
     * The logger instance for {@link EasyExtensionVersionUpdateTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionVersionUpdateTaskProcessor.class);

    /**
     * The instance of {@link ModelService}
     */
    @Override
    protected void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing version update task for easy extension '{}' and repository '{}'", extension.getId(),
                repository.getCode());
        if (getEventType(task) == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            // From Uninstall process
            extension.setInstalled(false);
            getModelService().save(extension);
        } else {
            // Install/Upgrade extension scenario
            extension.setVersion(new EnumMap<>(extension.getVersion()));
            extension.getVersion().put(ExtensionVersionType.INSTALLED, extension.getVersion().get(ExtensionVersionType.AVAILABLE));
            extension.setEasyVersion(new EnumMap<>(extension.getEasyVersion()));
            extension.getEasyVersion().put(ExtensionVersionType.INSTALLED, extension.getEasyVersion().get(ExtensionVersionType.AVAILABLE));
            extension.setRevision(new EnumMap<>(extension.getRevision()));
            extension.getRevision().put(ExtensionVersionType.INSTALLED, extension.getRevision().get(ExtensionVersionType.AVAILABLE));
            updateLastInstalledRevision(extension);
            extension.setCurrentPhase(getEasyHelper().getPhase(extension, ExtensionVersionType.AVAILABLE));
            extension.setHash(new EnumMap<>(extension.getHash()));
            extension.getHash().put(ExtensionVersionType.INSTALLED, extension.getHash().get(ExtensionVersionType.AVAILABLE));
            getModelService().save(extension);
        }
        LOG.info("Executed version update task for easy extension '{}' and repository '{}'", extension.getId(),
                repository.getCode());
    }

    private void updateLastInstalledRevision(EasyExtensionModel extension) {
        if (MapUtils.isNotEmpty(extension.getRevision()) && extension.getRevision().containsKey(ExtensionVersionType.INSTALLED)) {
            extension.setLastInstalledRevision(extension.getRevision().get(ExtensionVersionType.INSTALLED));
        }
    }

}

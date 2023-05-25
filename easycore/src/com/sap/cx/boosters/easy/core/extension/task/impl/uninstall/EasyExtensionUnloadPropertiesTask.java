/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.uninstall;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.history.PropertiesHistoryManager;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.core.extension.task.impl.common.FilePropertiesLoader;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;

/**
 * The implementation of {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask} to unload the properties
 * from SAP Commerce Configurations for an extension
 */
public class EasyExtensionUnloadPropertiesTask extends AbstractEasyExtensionTask {

    /* The logger constant for {@link EasyExtensionUnloadPropertiesTask} */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionUnloadPropertiesTask.class);

    /**
     * The instance of {@link FilePropertiesLoader}
     */
    private FilePropertiesLoader filePropertiesLoader;

    /**
     * The instance of {@link PropertiesHistoryManager}
     */
    private PropertiesHistoryManager propertiesHistoryManager;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        LOG.info("Executing unload properties task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        final var propertiesFile = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension), EASY_PROPERTIES_FILENAME);
        if (!Files.exists(propertiesFile)) {
            if (!parameters.isStartup()) {
                getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("'%s' file doesn't exist for easy extension '%s' of repository '%s'. Skipping ...", EASY_PROPERTIES_FILENAME, easyExtension.getId(), easyExtension.getRepoCode()));
            }
            LOG.debug("'{}' file doesn't exist for easy extension '{}'. Skipping ...", EASY_PROPERTIES_FILENAME, easyExtension.getId());
        } else {
            for (final Object key : filePropertiesLoader.loadProperties(propertiesFile.toFile()).entrySet()) {
                propertiesHistoryManager.restoreFromHistory(easyExtension, key.toString());
            }
        }
        LOG.info("Executed unload properties task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return parameters.isUninstall();
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.EASYEXTENSIONUNLOADPROPERTIESTASK;
    }

    /**
     * Sets file properties loader.
     *
     * @param filePropertiesLoader the file properties loader
     */
    public void setFilePropertiesLoader(FilePropertiesLoader filePropertiesLoader) {
        this.filePropertiesLoader = filePropertiesLoader;
    }

    /**
     * Sets properties history manager.
     *
     * @param propertiesHistoryManager the properties history manager
     */
    public void setPropertiesHistoryManager(PropertiesHistoryManager propertiesHistoryManager) {
        this.propertiesHistoryManager = propertiesHistoryManager;
    }
}

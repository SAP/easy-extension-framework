/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.uninstall;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.impl.common.FilePropertiesLoader;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.core.extension.task.history.PropertiesHistoryManager;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;

/**
 * The type Easy extension unload properties task.
 */
public class EasyExtensionUnloadPropertiesTask extends AbstractEasyExtensionTask {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionUnloadPropertiesTask.class);

    private FilePropertiesLoader filePropertiesLoader;

    private PropertiesHistoryManager propertiesHistoryManager;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        if (parameters.isUninstall()) {
            final var propertiesFile = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension), EASY_PROPERTIES_FILENAME);
            if (!Files.exists(propertiesFile)) {
                LOG.debug("'{}' file doesn't exist for easy extension '{}'. Skipping ...", EASY_PROPERTIES_FILENAME, easyExtension.getId());
            } else {
                for (final Object key : filePropertiesLoader.loadProperties(propertiesFile.toFile()).entrySet()) {
                    propertiesHistoryManager.restoreFromHistory(easyExtension, key.toString());
                }
            }
        } else {
            LOG.debug("Reload parameters disabled properties loading for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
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

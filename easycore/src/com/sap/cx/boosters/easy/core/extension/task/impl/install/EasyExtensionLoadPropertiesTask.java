/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.impl.common.FilePropertiesLoader;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.core.extension.task.history.PropertiesHistoryManager;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.util.Config;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;

/**
 * The type Easy extension load properties task.
 */
public class EasyExtensionLoadPropertiesTask extends AbstractEasyExtensionTask {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadPropertiesTask.class);

    private FilePropertiesLoader filePropertiesLoader;

    private PropertiesHistoryManager propertiesHistoryManager;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        if (parameters.isInitPropertiesEnabled()) {
            final var propertiesFile = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension), EASY_PROPERTIES_FILENAME);
            if (!Files.exists(propertiesFile)) {
                LOG.debug("'{}' file doesn't exist for easy extension '{}'. Skipping ...", EASY_PROPERTIES_FILENAME, easyExtension.getId());
            } else {
                for (final Map.Entry<Object, Object> envProp :
                        filePropertiesLoader.loadProperties(propertiesFile.toFile()).entrySet()) {
                    propertiesHistoryManager.logToHistory(easyExtension, envProp.getKey().toString(), envProp.getValue());
                    setProperty(envProp.getKey().toString(), envProp.getValue());
                }
            }
        } else {
            LOG.debug("Reload parameters disabled properties loading for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    private void setProperty(String key, Object valueObject) {
        String value = valueObject == null ? StringUtils.EMPTY : valueObject.toString();
        Config.setParameter(key, value);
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

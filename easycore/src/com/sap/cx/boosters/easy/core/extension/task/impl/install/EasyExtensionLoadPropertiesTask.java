/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.history.PropertiesHistoryManager;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.core.extension.task.impl.common.FilePropertiesLoader;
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
 * The implementation of {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask} to load the properties
 * defined in easy.properties file of an extension
 */
public class EasyExtensionLoadPropertiesTask extends AbstractEasyExtensionTask {

    /**
     * The logger constant for {@link EasyExtensionLoadPropertiesTask}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadPropertiesTask.class);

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
        LOG.info("Executing load properties task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        final var propertiesFile = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension), EASY_PROPERTIES_FILENAME);
        if (!Files.exists(propertiesFile)) {
            if (!parameters.isStartup()) {
                getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("'%s' file doesn't exist for easy extension '%s' of repository '%s'. Skipping ...", EASY_PROPERTIES_FILENAME, easyExtension.getId(), easyExtension.getRepoCode()));
            }
            LOG.debug("'{}' file doesn't exist for easy extension '{}'. Skipping ...", EASY_PROPERTIES_FILENAME, easyExtension.getId());
        } else {
            for (final Map.Entry<Object, Object> envProp :
                    filePropertiesLoader.loadProperties(propertiesFile.toFile()).entrySet()) {
                propertiesHistoryManager.logToHistory(easyExtension, envProp.getKey().toString(), envProp.getValue());
                setProperty(envProp.getKey().toString(), envProp.getValue());
            }
        }
        LOG.info("Executed load properties task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return parameters.isInitPropertiesEnabled() || parameters.isStartup() || parameters.isReinstall();
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.EASYEXTENSIONLOADPROPERTIESTASK;
    }

    /**
     * Sets the property in SAp Commerce configurations
     *
     * @param key         key of the property
     * @param valueObject value of the property
     */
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

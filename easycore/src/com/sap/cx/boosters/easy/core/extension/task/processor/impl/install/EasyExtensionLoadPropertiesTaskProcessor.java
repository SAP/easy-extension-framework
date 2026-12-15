/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.extension.task.history.PropertiesHistoryManager;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.common.FilePropertiesLoader;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.util.Config;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to load the properties
 * defined in easy.properties file of an extension
 */
public class EasyExtensionLoadPropertiesTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    /**
     * The logger constant for {@link EasyExtensionLoadPropertiesTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadPropertiesTaskProcessor.class);

    /**
     * The instance of {@link FilePropertiesLoader}
     */
    private FilePropertiesLoader filePropertiesLoader;

    /**
     * The instance of {@link PropertiesHistoryManager}
     */
    private PropertiesHistoryManager propertiesHistoryManager;

    @Override
    public void processTask(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        final EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing load properties task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing load properties task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        final String groovyResourcePath = getGroovyResourcePath(task);
        if (groovyResourcePath == null) {
            LOG.debug("groovyMainPath is not configured for extension '{}'; resolving '{}' directly under extension directory.", extension.getId(), EASY_PROPERTIES_FILENAME);
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("groovyMainPath not set for extension '%s'; loading '%s' from extension root.", extension.getId(), EASY_PROPERTIES_FILENAME));
        }
        final Path propertiesFile = groovyResourcePath != null
                ? Paths.get(getExtensionDirectory(task), groovyResourcePath, EASY_PROPERTIES_FILENAME)
                : Paths.get(getExtensionDirectory(task), EASY_PROPERTIES_FILENAME);
        if (!Files.exists(propertiesFile)) {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("'%s' file doesn't exist for easy extension '%s' of repository '%s'. Skipping ...", EASY_PROPERTIES_FILENAME, extension.getId(), repository.getCode()));
            LOG.debug("'{}' file doesn't exist for easy extension '{}'. Skipping ...", EASY_PROPERTIES_FILENAME, extension.getId());
        } else {
            for (final Map.Entry<Object, Object> envProp :
                    filePropertiesLoader.loadProperties(propertiesFile.toFile()).entrySet()) {
                propertiesHistoryManager.logToHistory(extension, envProp.getKey().toString(), envProp.getValue());
                setProperty(envProp.getKey().toString(), envProp.getValue());
            }
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed load properties task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.info("Executed load properties task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

    /**
     * Sets the property in SAp Commerce configurations
     *
     * @param key         key of the property
     * @param valueObject value of the property
     */
    private void setProperty(final String key, final Object valueObject) {
        final String value = valueObject == null ? StringUtils.EMPTY : valueObject.toString();
        Config.setParameter(key, value);
    }

    /**
     * Sets file properties loader.
     *
     * @param filePropertiesLoader the file properties loader
     */
    public void setFilePropertiesLoader(final FilePropertiesLoader filePropertiesLoader) {
        this.filePropertiesLoader = filePropertiesLoader;
    }

    /**
     * Sets properties history manager.
     *
     * @param propertiesHistoryManager the properties history manager
     */
    public void setPropertiesHistoryManager(final PropertiesHistoryManager propertiesHistoryManager) {
        this.propertiesHistoryManager = propertiesHistoryManager;
    }
}

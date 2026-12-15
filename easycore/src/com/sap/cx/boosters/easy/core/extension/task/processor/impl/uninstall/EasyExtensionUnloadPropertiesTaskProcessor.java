/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.uninstall;

import com.sap.cx.boosters.easy.core.extension.task.history.PropertiesHistoryManager;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.common.FilePropertiesLoader;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to unload the properties
 * from SAP Commerce Configurations for an extension
 */
public class EasyExtensionUnloadPropertiesTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    /* The logger constant for {@link EasyExtensionUnloadPropertiesTask} */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionUnloadPropertiesTaskProcessor.class);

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
        LOG.info("Executing unload properties task for easy extension '{}' and repository '{}'", extension.getId(),
                repository.getCode());
        final String groovyResourcePath = getGroovyResourcePath(task);
        if (groovyResourcePath == null) {
            LOG.debug("groovyMainPath is not configured for extension '{}'; resolving '{}' directly under extension directory.", extension.getId(), EASY_PROPERTIES_FILENAME);
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("groovyMainPath not set for extension '%s'; unloading '%s' from extension root.", extension.getId(), EASY_PROPERTIES_FILENAME));
        }
        final Path propertiesFile = groovyResourcePath != null
                ? Paths.get(getExtensionDirectory(task), groovyResourcePath, EASY_PROPERTIES_FILENAME)
                : Paths.get(getExtensionDirectory(task), EASY_PROPERTIES_FILENAME);
        if (!Files.exists(propertiesFile)) {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("'%s' file doesn't exist for easy extension '%s' of repository '%s'. Skipping ...", EASY_PROPERTIES_FILENAME, extension.getId(), repository.getCode()));
            LOG.debug("'{}' file doesn't exist for easy extension '{}'. Skipping ...", EASY_PROPERTIES_FILENAME, extension.getId());
        } else {
            for (final Map.Entry<Object, Object> entry : filePropertiesLoader.loadProperties(propertiesFile.toFile()).entrySet()) {
                propertiesHistoryManager.restoreFromHistory(extension, entry.getKey().toString());
            }
        }
        LOG.info("Executed unload properties task for easy extension '{}' and repository '{}'", extension.getId(),
                repository.getCode());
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

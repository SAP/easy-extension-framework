/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} to copy the easy
 * extension from one directory to another
 */
public class EasyExtensionCopyTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    /**
     * The logger instance for {@link EasyExtensionCopyTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCopyTaskProcessor.class);

    @Override
    protected void processTask(EasyExtensionTaskModel task) {
        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing extension copy task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing extension copy task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        try {
            File sourceDirectory = Path.of(getEasyHelper().getRepositoryDirectory(extension)).toFile();
            if (!sourceDirectory.exists()) {
                throw new EasySystemException("easy extension is not available in repository directory.");
            }
            File targetDirectory = Path.of(getEasyHelper().getAvailableVersionDirectory(extension)).toFile();
            if (targetDirectory.exists()) {
                LOG.debug("Extension directory {} already exists, deleting it.", targetDirectory.getAbsolutePath());
                FileUtils.deleteDirectory(targetDirectory);
            }
            boolean directoriesCreated = targetDirectory.mkdirs();
            if (directoriesCreated) {
                LOG.debug("Extension directory is created. Copying extension from {} to {}", sourceDirectory.getAbsolutePath(), targetDirectory.getAbsolutePath());
                FileUtils.copyDirectory(sourceDirectory, targetDirectory, true);
            } else {
                throw new EasySystemException("Could not create directory for easy extension installation to copy the extension files.");
            }
        } catch (IOException exception) {
            throw new EasySystemException("Could not copy extension for installation.", exception);
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executed extension copy task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));
        LOG.info("Executed extension copy task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

}

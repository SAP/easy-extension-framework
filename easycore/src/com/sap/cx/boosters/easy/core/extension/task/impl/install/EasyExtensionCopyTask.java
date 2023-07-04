/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

/**
 * The implementation of {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask} to copy the easy
 * extension from one directory to another
 */
public class EasyExtensionCopyTask extends AbstractEasyExtensionTask {

    /**
     * The logger instance for {@link EasyExtensionCopyTask}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCopyTask.class);

    @Override
    protected EasyExtensionTaskResult performTask(EasyExtension extension, EasyExtensionActionParameters params) throws EasyCoreException {
        LOG.info("Executing extension copy task for easy extension '{}' and repository '{}'", extension.getId(),
                extension.getRepoCode());
        try {
            File sourceDirectory = Path.of(easyCoreHelper.getRepositoryDirectory(extension)).toFile();
            if(!sourceDirectory.exists()){
                throw new EasySystemException("easy extension is not available in repository directory.");
            }
            File targetDirectory;
            if (extension.isInstalled()) {
                targetDirectory =
                        Path.of(easyCoreHelper.getAvailableVersionDirectory(extension)).toFile();
            } else {
                targetDirectory = Path.of(easyCoreHelper.getInstallationDirectory(extension)).toFile();
            }
            if (!targetDirectory.exists()) {
                boolean directoriesCreated = targetDirectory.mkdirs();
                LOG.debug("Extension directory {} created.", directoriesCreated ? "is" : "is not");
            }
            FileUtils.copyDirectory(sourceDirectory, targetDirectory, true);
        } catch (IOException exception) {
            throw new EasySystemException("Could not copy extension for installation.", exception);
        }
        LOG.info("Executed extension copy task for easy extension '{}' and repository '{}'", extension.getId(),
                extension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return !parameters.isStartup() && !parameters.isReinstall();
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.EXTENSIONCOPY;
    }
}

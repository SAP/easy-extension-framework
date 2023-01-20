/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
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

    /** The logger instance for {@link EasyExtensionCopyTask} */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCopyTask.class);

    @Override
    protected EasyExtensionTaskResult performTask(EasyExtension extension, EasyExtensionActionParameters params) throws EasyCoreException {
        if (!params.isInitImpexEnabled()) {
            LOG.debug("Extension copy is not executed on startup or on slave nodes.");
        }
        try {
            File sourceDirectory = Path.of(easyCoreHelper.getRepositoryDirectory(extension)).toFile();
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
            throw new EasyCoreException("Could not copy extension for installation.", exception);
        }
        return EasyExtensionTaskResult.SUCCESS;
    }
}

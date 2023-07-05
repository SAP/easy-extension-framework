/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.common;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.core.impex.EasyImportService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_IMPEX_FILENAME;

/**
 * The implementation of {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask} for importing the impex
 * scripts from an extension.
 */
public class EasyExtensionImpExImportTask extends AbstractEasyExtensionTask {

    /**
     * The logger constant for {@link EasyExtensionImpExImportTask}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTask.class);

    /**
     * The instance {@link EasyImportService}.
     */
    protected EasyImportService easyImportService;

    /**
     * The impex directory to import
     */
    private String impExDirectory;

    /**
     * The flag to indicate if the default impex file (easy.impex) to be imported from extension
     */
    private boolean importDefaultImpExFile;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        LOG.info("Executing impex import task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        importDefaultImpExFile(easyExtension, parameters);
        importImpExFolder(easyExtension, parameters);
        LOG.info("Executed impex import task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        if (parameters.isUninstall()) {
            return true;
        } else if (parameters.isInitImpexEnabled()) {
            return !(parameters.isStartup() || parameters.isReinstall());
        } else {
            return false;
        }
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.IMPEXIMPORT;
    }

    /**
     * imports the impex scripts from the impex folder of easy extension
     *
     * @param easyExtension the easy extension
     */
    private void importImpExFolder(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {

        final File impexDirectory;
        if (parameters.isUninstall() || parameters.isReinstall()) {
            impexDirectory = Path.of(easyCoreHelper.getInstallationDirectory(easyExtension), getImpExDirectory()).toFile();
        } else {
            impexDirectory = Path.of(easyCoreHelper.getAvailableVersionDirectory(easyExtension), getImpExDirectory()).toFile();
        }
        if (!impexDirectory.exists()) {
            if (!parameters.isStartup()) {
                getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("The directory '%s' doesn't exist in easy extension '%s'. Ignoring ...", impexDirectory.getName(),
                        easyExtension.getId()));
            }
            LOG.debug("The directory '{}' doesn't exist in easy extension '{}'.", impexDirectory.getName(),
                    easyExtension.getId());
        } else {
            easyImportService.importImpExScripts(easyExtension, impexDirectory, parameters.getLocalEventId(), getTask(), false);
        }
    }

    /**
     * imports the impex script (easy.impex) from easy extension if it's import is enabled
     *
     * @param easyExtension the easy extension
     */
    private void importDefaultImpExFile(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        if (importDefaultImpExFile) {
            final File impexFile;
            if (parameters.isUninstall() || parameters.isReinstall()) {
                impexFile = Path.of(easyCoreHelper.getInstallationDirectory(easyExtension),
                        EASY_IMPEX_FILENAME).toFile();
            } else {
                impexFile = Path.of(easyCoreHelper.getAvailableVersionDirectory(easyExtension), getImpExDirectory()).toFile();
            }
            if (!impexFile.exists()) {
                LOG.debug("Impex file '{}' doesn't exist in easy extension '{}'.", impexFile.getName(), easyExtension.getId());
            } else {
                easyImportService.importImpexFile(easyExtension, impexFile, parameters.getLocalEventId(), getTask(), false);
            }
        }
    }

    /**
     * Sets easy import service.
     *
     * @param easyImportService the easy import service
     */
    public void setEasyImportService(EasyImportService easyImportService) {
        this.easyImportService = easyImportService;
    }

    /**
     * Gets imp ex directory.
     *
     * @return the imp ex directory
     */
    public String getImpExDirectory() {
        return impExDirectory;
    }

    /**
     * Sets imp ex directory.
     *
     * @param impExDirectory the imp ex directory
     */
    public void setImpExDirectory(String impExDirectory) {
        this.impExDirectory = impExDirectory;
    }

    /**
     * Sets import default imp ex file.
     *
     * @param importDefaultImpExFile the import default imp ex file
     */
    public void setImportDefaultImpExFile(boolean importDefaultImpExFile) {
        this.importDefaultImpExFile = importDefaultImpExFile;
    }
}

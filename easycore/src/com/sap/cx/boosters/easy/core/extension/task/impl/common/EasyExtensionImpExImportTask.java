/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.common;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.core.impex.EasyImportService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_IMPEX_FILENAME;

/**
 * The type Easy extension imp ex import task.
 */
public class EasyExtensionImpExImportTask extends AbstractEasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTask.class);

    /**
     * The Easy import service.
     */
    protected EasyImportService easyImportService;

    private String impExDirectory;

    private boolean importDefaultImpExFile;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        if (parameters.isInitImpexEnabled() || parameters.isUninstall()) {

            importDefaultImpExFile(easyExtension);
            importImpExFolder(easyExtension);

        } else {
            LOG.debug("Action parameters disabled ImpEx import for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    private void importImpExFolder(EasyExtension easyExtension) {
        final var impexDirectory =
                Path.of(easyCoreHelper.getAvailableVersionDirectory(easyExtension), getImpExDirectory()).toFile();

        if (!impexDirectory.exists()) {
            LOG.debug("The directory '{}' doesn't exist in easy extension '{}'.", impexDirectory.getName(),
                    easyExtension.getId());
        } else {
            easyImportService.importImpExScripts(easyExtension, impexDirectory, false);
        }
    }

    private void importDefaultImpExFile(EasyExtension easyExtension) {
        if (importDefaultImpExFile) {
            final var impexFile = Path.of(easyCoreHelper.getAvailableVersionDirectory(easyExtension),
                    EASY_IMPEX_FILENAME).toFile();
            if (!impexFile.exists()) {
                LOG.debug("Impex file '{}' doesn't exist in easy extension '{}'.", impexFile.getName(), easyExtension.getId());
            } else {
                easyImportService.importImpexFile(easyExtension, impexFile, false);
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

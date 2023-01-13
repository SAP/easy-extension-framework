/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.tasks.common.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyImportService;
import com.sap.cx.boosters.easy.core.tasks.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_IMPEX_FILENAME;

/**
 * The type Easy extension imp ex import task.
 */
public class EasyExtensionImpExImportTask extends AbstractEasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTask.class);

    protected EasyImportService easyImportService;

    private String impExDirectory;

    private boolean importDefaultImpExFile;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        if (parameters.isInitImpexEnabled()) {

            importDefaultImpExFile(easyExtension);
            importImpExFolder(easyExtension);

        } else {
            LOG.debug("Reload parameters disabled ImpEx import for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    private void importImpExFolder(EasyExtension easyExtension) {
        final var impexDirectory =
                new File(easyExtensionHelper.getAvailableVersionDirectory(easyExtension) + File.separator + getImpExDirectory());

        if (!impexDirectory.exists()) {
            LOG.debug("The directory '{}' doesn't exist in easy extension '{}'.", impexDirectory.getName(),
                    easyExtension.getId());
        } else {
            easyImportService.importImpExScripts(easyExtension, impexDirectory, false);
        }
    }

    private void importDefaultImpExFile(EasyExtension easyExtension){
        if(importDefaultImpExFile) {
            var file = easyExtensionHelper.getAvailableVersionDirectory(easyExtension) + File.separator + EASY_IMPEX_FILENAME;
            final var impexFile = new File(file);
            if (!impexFile.exists()) {
                LOG.debug("Impex file '{}' doesn't exist in easy extension '{}'.", file, easyExtension.getId());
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

    public String getImpExDirectory() {
        return impExDirectory;
    }

    public void setImpExDirectory(String impExDirectory) {
        this.impExDirectory = impExDirectory;
    }

    public void setImportDefaultImpExFile(boolean importDefaultImpExFile) {
        this.importDefaultImpExFile = importDefaultImpExFile;
    }
}

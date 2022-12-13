/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.tasks.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyImportService;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easy.core.tasks.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_IMPEX_DIR;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_IMPEX_FILENAME;

/**
 * The type Easy extension imp ex import task.
 */
public class EasyExtensionImpExImportTask extends AbstractEasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTask.class);

    private EasyImportService easyImportService;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionReloadParameters parameters) throws EasyCoreException {
        if (parameters.isInitImpexEnabled()) {
            var file = easyExtension.getPath() + File.separator + EASY_IMPEX_FILENAME;
            final var impexFile = new File(file);

            if (!impexFile.exists()) {
                LOG.debug("Impex file '{}' doesn't exist in easy extension '{}'.", file, easyExtension.getId());
            } else {
                easyImportService.importImpexFile(easyExtension, impexFile, false);
            }

            final var impexDirectory = new File(easyExtension.getPath() + File.separator + EASY_IMPEX_DIR);

            if (!impexDirectory.exists()) {
                LOG.debug("The directory '{}' doesn't exist in easy extension '{}'.", impexDirectory.getName(),
                        easyExtension.getId());
            } else {
                easyImportService.importImpExScripts(easyExtension, impexDirectory, false);
            }

        } else {
            LOG.debug("Reload parameters disabled ImpEx import for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    /**
     * Sets easy import service.
     *
     * @param easyImportService the easy import service
     */
    public void setEasyImportService(EasyImportService easyImportService) {
        this.easyImportService = easyImportService;
    }
}

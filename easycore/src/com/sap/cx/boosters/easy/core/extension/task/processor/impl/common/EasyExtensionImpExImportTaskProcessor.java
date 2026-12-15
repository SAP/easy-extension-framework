/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.processor.EasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.impex.EasyImportService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;

/**
 * The implementation of {@link EasyExtensionTaskProcessor} for importing the impex
 * scripts from an extension.
 */
public class EasyExtensionImpExImportTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    /**
     * The logger constant for {@link EasyExtensionImpExImportTaskProcessor}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionImpExImportTaskProcessor.class);

    /**
     * The instance {@link EasyImportService}.
     */
    protected EasyImportService easyImportService;

    /**
     * The impex directory to import
     */
    private String impexInstallDirectory;

    private String impexUnInstallDirectory;

    @Override
    public void processTask(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        final EasyRepositoryModel repository = getRepository(task);

        LOG.info("Executing impex import task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Executing impEx import task for easy extension '%s' and repository '%s'", extension.getId(), repository.getCode()));

        if (List.of(EasyEventTypeEnum.INSTALL_EXTENSION, EasyEventTypeEnum.UNINSTALL_EXTENSION).contains(task.getLocalEvent().getGlobalEvent().getType())) {
            importImpExFolder(task);
        } else {
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), "Executing impEx import task is not applicable for re-installation.");
            LOG.info("Impex import task is not applicable for re-installation.");
        }

        LOG.info("Executed impex import task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());
    }

    /**
     * imports the impex scripts from the impex folder of easy extension
     *
     * @param task the easy extension task
     */
    private void importImpExFolder(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        final String groovyResourcePath = getGroovyResourcePath(task);
        final String impExDir = getImpExDirectory(task);
        if (groovyResourcePath == null) {
            LOG.debug("groovyMainPath is not configured for extension '{}'; resolving impex directory directly under extension directory.", extension.getId());
        }
        if (impExDir == null) {
            LOG.info("Impex directory is not configured for easy extension '{}'. Skipping ...", extension.getId());
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Impex directory is not configured for easy extension '%s'. Skipping ...", extension.getId()));
            return;
        }
        final Path impexDirectoryPath = groovyResourcePath != null
                ? Path.of(getExtensionDirectory(task), groovyResourcePath, impExDir)
                : Path.of(getExtensionDirectory(task), impExDir);
        if (impexDirectoryPath.toFile().exists()) {
            easyImportService.importImpExScripts(task, impexDirectoryPath.toFile(), false);
        } else {
            LOG.info("Impex directory doesn't exist in the easy extension '{}'", extension.getId());
            getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Impex directory doesn't exist in the easy extension '%s'", extension.getId()));
        }
    }

    /**
     * Sets easy import service.
     *
     * @param easyImportService the easy import service
     */
    public void setEasyImportService(final EasyImportService easyImportService) {
        this.easyImportService = easyImportService;
    }

    /**
     * Gets imp ex directory.
     *
     * @return the imp ex directory
     */
    public String getImpExDirectory(final EasyExtensionTaskModel task) {
        if (getEventType(task) == EasyEventTypeEnum.INSTALL_EXTENSION) {
            return impexInstallDirectory;
        }
        if (getEventType(task) == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            return impexUnInstallDirectory;
        }
        throw new UnsupportedOperationException("Impex import is not support for this event type.");
    }

    public void setImpexInstallDirectory(final String impexInstallDirectory) {
        this.impexInstallDirectory = impexInstallDirectory;
    }

    public void setImpexUnInstallDirectory(final String impexUnInstallDirectory) {
        this.impexUnInstallDirectory = impexUnInstallDirectory;
    }
}

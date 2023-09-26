/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.impex.EasyImportService;
import de.hybris.platform.impex.jalo.ImpExException;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.impex.ImportConfig;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.StreamBasedImpExResource;
import de.hybris.platform.util.ThreadUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;


/**
 * The default implementation of {@link EasyImportService}
 */
public class DefaultEasyImportService implements EasyImportService {

    /**
     * The logger constant for {@link DefaultEasyImportService}
     */
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyImportService.class);

    /**
     * The instance of {@link ImportService}
     */
    private ImportService importService;

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    /**
     * The instance of {@link EasyCoreHelper}
     */
    private EasyCoreHelper easyCoreHelper;

    private EasyEventLogger easyEventLogger;

    @Override
    public void importImpexFile(final EasyExtension easyExtension, final File file, String eventId, EasyEventTask task, final boolean legacyMode) {
        try (final InputStream stream = new FileInputStream(file)) {

            LOG.info("Importing [{}]...", file.getPath());
            easyEventLogger.logMessage(eventId, task, String.format("Starting impex import for '%s'", file.getName()));
            String extensionHeader = String.format("$extensionPath=file://%s %s",
                    easyCoreHelper.getInstallationDirectory(easyExtension),
                    System.lineSeparator());
            InputStream headerInputStream = new ByteArrayInputStream(extensionHeader.getBytes(StandardCharsets.UTF_8));
            SequenceInputStream sequenceInputStream = new SequenceInputStream(headerInputStream, stream);

            final var importConfig = new ImportConfig();
            importConfig.setScript(new StreamBasedImpExResource(sequenceInputStream, getFileEncoding()));
            importConfig.setLegacyMode(legacyMode);
            importConfig.setRemoveOnSuccess(false);

            var numberExpression = configurationService.getConfiguration().getString("easy.impex.max-threads", "4");
            importConfig.setMaxThreads(ThreadUtilities.getNumberOfThreadsFromExpression(numberExpression, 4));
            final var importResult = getImportService().importData(importConfig);
            if (importResult.isError()) {
                LOG.error("Import failed for [{}]...", file.getPath());
                easyEventLogger.logError(eventId, task, new ImpExException(importResult.getUnresolvedLines().getPreview()));
            } else {
                easyEventLogger.logMessage(eventId, task, String.format("Finished impex import for '%s'.", file.getName()));
            }
        } catch (final Exception e) {
            easyEventLogger.logError(eventId, task, e);
            LOG.error("Import failed for [{}]...", file.getPath(), e);
        }
    }

    @Override
    public void importImpExScripts(final EasyExtension easyExtension, File impExDirectory, String eventId, EasyEventTask task, boolean legacyMode) {
        try (var pathStream = Files.list(impExDirectory.toPath())) {
            List<Path> impexFilesOrSubDirectories =
                    pathStream.sorted().filter(path -> Files.isDirectory(path) || path.toString().endsWith(".impex")).toList();

            impexFilesOrSubDirectories.forEach(path -> processImport(easyExtension, path, eventId, task, legacyMode));

        } catch (final Exception e) {
            easyEventLogger.logError(eventId, task, e);
            LOG.error("Import failed for impEx scripts from directory [{}]...", impExDirectory.getPath(), e);
        }
    }

    /**
     * Processes the import recursively if the path is a directory otherwise import as a file
     *
     * @param easyExtension the easy extension
     * @param path          the path to import the impex from
     * @param eventId       the event id
     * @param task          the task
     * @param legacyMode    if the legacy more import to be used for impex import process
     */
    private void processImport(final EasyExtension easyExtension, final Path path, String eventId, EasyEventTask task, boolean legacyMode) {
        if (Files.isDirectory(path)) {
            this.importImpExScripts(easyExtension, path.toFile(), eventId, task, legacyMode);
        } else {
            this.importImpexFile(easyExtension, path.toFile(), eventId, task, legacyMode);
        }
    }

    /**
     * Gets file encoding.
     *
     * @return the file encoding
     */
    protected String getFileEncoding() {
        return StandardCharsets.UTF_8.name();
    }

    /**
     * Gets import service.
     *
     * @return the importService
     */
    public ImportService getImportService() {
        return importService;
    }

    /**
     * Sets import service.
     *
     * @param importService the importService to set
     */
    public void setImportService(final ImportService importService) {
        this.importService = importService;
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets easy core helper.
     *
     * @param easyCoreHelper the easy core helper
     */
    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }
}

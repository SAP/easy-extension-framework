/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex.impl;

import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationService;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.impex.EasyImportService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;

import de.hybris.platform.impex.jalo.ImpExException;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.impex.ImportConfig;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.StreamBasedImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.util.ThreadUtilities;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The default implementation of {@link EasyImportService}
 */
public class DefaultEasyImportService implements EasyImportService {

    /**
     * The logger constant for {@link DefaultEasyImportService}
     */
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyImportService.class);

    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    /** Shorter ones, such as "en", are not secret and would be found in other words. */
    private static final int SHORTEST_HIDDEN_VALUE = 4;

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

    private EasyLogger easyLogger;

    private ModelService modelService;

    private EasyConfigurationService easyConfigurationService;

    @Override
    public void importImpexFile(final EasyExtensionTaskModel task, final File file, final boolean legacyMode) {
        try (final InputStream stream = new FileInputStream(file)) {
            LOG.info("Importing [{}]...", file.getPath());

            final EasyLocalEventModel localEvent = task.getLocalEvent();
            easyLogger.logMessage(localEvent, task.getType(),
                String.format("Starting impex import for '%s'", file.getName()));
            final StringBuilder extensionHeader = new StringBuilder();
            extensionHeader.append(
                String.format("$extensionPath=file://%s %s", getExtensionDirectory(task), System.lineSeparator()));
            extensionHeader.append(getEasyConfigurationHeader(easyConfigurationService.getConfigurationForExtension(localEvent.getGlobalEvent().getExtension())))
                .append(System.lineSeparator());

            LOG.debug("The header has {} characters.", extensionHeader.length());

            final InputStream headerInputStream =
                new ByteArrayInputStream(extensionHeader.toString().getBytes(StandardCharsets.UTF_8));
            final SequenceInputStream sequenceInputStream = new SequenceInputStream(headerInputStream, stream);

            final var importConfig = new ImportConfig();
            importConfig.setScript(new StreamBasedImpExResource(sequenceInputStream, getFileEncoding()));
            importConfig.setLegacyMode(legacyMode);
            importConfig.setRemoveOnSuccess(false);

            final var numberExpression = configurationService.getConfiguration().getString("easy.impex.max-threads", "4");
            importConfig.setMaxThreads(ThreadUtilities.getNumberOfThreadsFromExpression(numberExpression, 4));
            final var importResult = getImportService().importData(importConfig);
            if (importResult.isError()) {
                LOG.error("Import failed for [{}]...", file.getPath());
                if (null != importResult.getUnresolvedLines()) {
                    easyLogger.logWarning(task.getLocalEvent(), task.getType(),
                        new ImpExException(withoutValues(importResult.getUnresolvedLines().getPreview(),
                            easyConfigurationService.getConfigurationForExtension(localEvent.getGlobalEvent().getExtension()))));
                } else {
                    easyLogger.logWarning(task.getLocalEvent(), task.getType(),
                        new ImpExException("Unknown error..."));
                }
                if (task.getStatus() == EasyEventStatusType.RUNNING) {
                    modelService.refresh(task);
                    task.setStatus(EasyEventStatusType.WARNING);
                    modelService.save(task);
                }
            } else {
                easyLogger.logMessage(task.getLocalEvent(), task.getType(),
                    String.format("Finished impEx import for '%s'.", file.getName()));
            }
        } catch (final Exception exception) {
            easyLogger.logError(task.getLocalEvent(), task.getType(), exception);
            if (task.getStatus() == EasyEventStatusType.RUNNING) {
                modelService.refresh(task);
                task.setStatus(EasyEventStatusType.WARNING);
                modelService.save(task);
            }
            LOG.error("Import failed for [{}]...", file.getPath(), exception);
        }
    }

    /**
     * The lines of a failed import have the values of the macros, for example a password. The name of the macro says enough.
     */
    static String withoutValues(final String lines, final Map<String, Object> configuration) {
        final List<Map.Entry<String, Object>> texts = configuration.entrySet().stream()
            .filter(entry -> entry.getValue() instanceof String && toOneLine(entry.getValue()).trim().length() >= SHORTEST_HIDDEN_VALUE)
            .sorted(Comparator.comparingInt(entry -> -toOneLine(entry.getValue()).trim().length()))
            .toList();
        String result = lines;
        for (final Map.Entry<String, Object> text : texts) {
            result = StringUtils.replace(result, toOneLine(text.getValue()).trim(), "$easy-config." + toOneLine(text.getKey()));
        }
        return result;
    }

    static String getEasyConfigurationHeader(final Map<String, Object> configurations) {
        final StringBuilder extensionHeader = new StringBuilder();
        configurations.forEach((key, value) -> extensionHeader.append(
            String.format("$easy-config.%s=%s %s", toOneLine(key), toOneLine(value), System.lineSeparator())));

        return extensionHeader.toString();
    }

    /**
     * A macro ends with its line, so the rest of a text with several lines would be read as ImpEx.
     */
    private static String toOneLine(final Object value) {
        return LINE_BREAK.matcher(String.valueOf(value)).replaceAll(" ");
    }

    private String getExtensionDirectory(final EasyExtensionTaskModel task) {
        if (task.getLocalEvent().getGlobalEvent().getType() == EasyEventTypeEnum.INSTALL_EXTENSION) {
            return easyCoreHelper.getAvailableVersionDirectory(task.getLocalEvent().getGlobalEvent());
        } else {
            return easyCoreHelper.getInstallationDirectory(task.getLocalEvent().getGlobalEvent());
        }
    }

    @Override
    public void importImpExScripts(final EasyExtensionTaskModel task, final File impExDirectory, final boolean legacyMode) {
        try (var pathStream = Files.list(impExDirectory.toPath())) {
            final List<Path> impexFilesOrSubDirectories =
                pathStream.sorted().filter(path -> Files.isDirectory(path) || path.toString().endsWith(".impex"))
                    .toList();
            impexFilesOrSubDirectories.forEach(path -> processImport(task, path, legacyMode));

        } catch (final Exception exception) {
            easyLogger.logError(task.getLocalEvent(), task.getType(), exception);
            if (task.getStatus() == EasyEventStatusType.RUNNING) {
                modelService.refresh(task);
                task.setStatus(EasyEventStatusType.WARNING);
                modelService.save(task);
            }
            LOG.error("Import failed for impEx scripts from directory [{}]...", impExDirectory.getPath(), exception);
        }
    }

    /**
     * Processes the import recursively if the path is a directory otherwise import as a file
     *
     * @param task
     *     the easy extension task
     * @param path
     *     the path to import the impex from
     * @param legacyMode
     *     if the legacy more import to be used for impex import process
     */
    private void processImport(final EasyExtensionTaskModel task, final Path path, final boolean legacyMode) {
        if (Files.isDirectory(path)) {
            this.importImpExScripts(task, path.toFile(), legacyMode);
        } else {
            this.importImpexFile(task, path.toFile(), legacyMode);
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
     * @param importService
     *     the importService to set
     */
    public void setImportService(final ImportService importService) {
        this.importService = importService;
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService
     *     the configuration service
     */
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets easy core helper.
     *
     * @param easyCoreHelper
     *     the easy core helper
     */
    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    public void setEasyLogger(final EasyLogger easyLogger) {
        this.easyLogger = easyLogger;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyConfigurationService(final EasyConfigurationService easyConfigurationService) {
        this.easyConfigurationService = easyConfigurationService;
    }
}

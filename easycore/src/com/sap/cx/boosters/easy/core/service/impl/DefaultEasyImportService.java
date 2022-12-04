/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.service.EasyImportService;
import de.hybris.platform.servicelayer.impex.ImportConfig;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.StreamBasedImpExResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;


/**
 * The default implementation of {@link EasyImportService}
 */
public class DefaultEasyImportService implements EasyImportService {
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyImportService.class);
    private ImportService importService;

    @Override
    public void importImpexFile(final File file, final boolean legacyMode) {
        final String message = "Importing [" + file.getPath() + "]...";
        try (final InputStream stream = new FileInputStream(file)) {

            LOG.debug(message);

            final var importConfig = new ImportConfig();
            importConfig.setScript(new StreamBasedImpExResource(stream, getFileEncoding()));
            importConfig.setLegacyMode(legacyMode);

            final var importResult = getImportService().importData(importConfig);
            if (importResult.isError()) {
                LOG.error("{} FAILED", message);
            }
        } catch (final Exception e) {
            LOG.error("{} FAILED", message, e);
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

}

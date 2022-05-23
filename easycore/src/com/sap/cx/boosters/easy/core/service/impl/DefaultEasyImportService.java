/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import de.hybris.platform.servicelayer.impex.ImportConfig;
import de.hybris.platform.servicelayer.impex.ImportResult;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.StreamBasedImpExResource;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.service.EasyImportService;


/**
 *
 */
public class DefaultEasyImportService implements EasyImportService
{
	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyImportService.class);
	private ImportService importService;

	public void importImpexFile(final File file, final boolean legacyMode)
	{
		final String message = String.format("Importing [%s]...", file.getPath());

		try (final InputStream stream = new FileInputStream(file))
		{
			LOG.info(message);
			final ImportConfig importConfig = new ImportConfig();
			importConfig.setScript(new StreamBasedImpExResource(stream, getFileEncoding()));
			importConfig.setLegacyMode(Boolean.valueOf(legacyMode));

			final ImportResult importResult = getImportService().importData(importConfig);
			if (importResult.isError() && LOG.isErrorEnabled())
			{
				LOG.error(String.format("%s FAILED", message));
			}
		}
		catch (final Exception e)
		{
			LOG.error(String.format("%s FAILED", message), e);
		}
	}

	protected String getFileEncoding()
	{
		return StandardCharsets.UTF_8.name();
	}

	/**
	 * @return the importService
	 */
	public ImportService getImportService()
	{
		return importService;
	}

	/**
	 * @param importService
	 *           the importService to set
	 */
	public void setImportService(final ImportService importService)
	{
		this.importService = importService;
	}

}

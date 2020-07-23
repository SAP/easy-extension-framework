/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.service.impl;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

import de.hybris.platform.catalog.model.CatalogUnawareMediaModel;
import de.hybris.platform.core.model.media.MediaModel;
import de.hybris.platform.servicelayer.exceptions.SystemException;
import de.hybris.platform.servicelayer.media.MediaService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.util.Config;

import java.io.InputStream;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Required;

import com.fasterxml.jackson.databind.JsonNode;
import com.sap.cx.boosters.webhook.dao.WebhookDao;
import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;
import com.sap.cx.boosters.webhook.model.WebhookModel;
import com.sap.cx.boosters.webhook.service.WebhookService;


public class DefaultWebhookService implements WebhookService {

	private static final Logger LOG = LoggerFactory.getLogger(DefaultWebhookService.class);

	private MediaService mediaService;
	private ModelService modelService;
	private FlexibleSearchService flexibleSearchService;


	@Autowired
	private WebhookDao webhookDaoImpl;

	@Override
	public void processRequest(final String path, final JsonNode jsonObject,
			final ProcessResponseWsDTO responseDTO) {

		try {
			LOG.debug("Entering DefaultWebhookService.processRequest(), path:{}, jsonObject:{}",
					path, jsonObject);
			System.out.println("Entering DefaultWebhookService.processRequest(), path:"
					+ path + ", jsonObject:[" + jsonObject + "]");
			Config.setParameter("db.log.active", "true");

			//Get WebhookModel using path
			final WebhookModel webhookModel = getwebhookByPath(path);
			System.out.println("Retrieved webhookModel, script:[" + webhookModel.getScript() + "]");

			//To be implemented.

		}
		finally {
			Config.setParameter("db.log.active", "false");
			LOG.debug("Exiting DefaultWebhookService.processRequest()");
		}

	}


	@Override
	public WebhookModel getwebhookByPath(final String path) {

		validateParameterNotNull(path, "Path must not be null");

		return webhookDaoImpl.getWebhookByPath(path);
	}


	@Override
	public String getHybrisLogoUrl(final String logoCode) {
		final MediaModel media = mediaService.getMedia(logoCode);

		// Keep in mind that with Slf4j you don't need to check if debug is enabled, it is done under the hood.
		LOG.debug("Found media [code: {}]", media.getCode());

		return media.getURL();
	}


	@Override
	public void createLogo(final String logoCode) {

		final Optional<CatalogUnawareMediaModel> existingLogo = findExistingLogo(logoCode);

		final CatalogUnawareMediaModel media = existingLogo.isPresent() ? existingLogo.get()
				: modelService.create(CatalogUnawareMediaModel.class);
		media.setCode(logoCode);
		media.setRealFileName("sap-hybris-platform.png");
		modelService.save(media);

		mediaService.setStreamForMedia(media, getImageStream());
	}


	private final static String FIND_LOGO_QUERY = "SELECT {" + CatalogUnawareMediaModel.PK + "} FROM {"
			+ CatalogUnawareMediaModel._TYPECODE + "} WHERE {" + CatalogUnawareMediaModel.CODE + "}=?code";


	private Optional<CatalogUnawareMediaModel> findExistingLogo(final String logoCode) {

		final FlexibleSearchQuery fQuery = new FlexibleSearchQuery(FIND_LOGO_QUERY);
		fQuery.addQueryParameter("code", logoCode);

		try {
			return Optional.of(flexibleSearchService.searchUnique(fQuery));
		}
		catch (final SystemException e) {
			return Optional.empty();
		}
	}

	private InputStream getImageStream() {
		return DefaultWebhookService.class.getResourceAsStream("/webhook/sap-hybris-platform.png");
	}

	@Required
	public void setMediaService(final MediaService mediaService) {
		this.mediaService = mediaService;
	}

	@Required
	public void setModelService(final ModelService modelService) {
		this.modelService = modelService;
	}

	@Required
	public void setFlexibleSearchService(final FlexibleSearchService flexibleSearchService) {
		this.flexibleSearchService = flexibleSearchService;
	}
}

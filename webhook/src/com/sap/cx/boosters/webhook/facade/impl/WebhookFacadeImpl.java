/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.facade.impl;

import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;
import com.sap.cx.boosters.webhook.facade.WebhookFacade;
import com.sap.cx.boosters.webhook.model.WebhookModel;
import com.sap.cx.boosters.webhook.service.GroovyService;
import com.sap.cx.boosters.webhook.service.WebhookService;

/**
 *
 */
@Component("webhookFacade")
public class WebhookFacadeImpl implements WebhookFacade {

	private static final Logger LOG = LoggerFactory.getLogger(WebhookFacadeImpl.class);

	@Autowired
	private WebhookService webhookService;

	@Autowired
	private GroovyService groovyService;

	@Override
	public void processRequest(final String path, final String requestJSON, final ProcessResponseWsDTO responseDTO)
	{

		try {
			LOG.debug("Entering WebhookFacadeImpl.processRequest(), path:{}, jsonObject:{}", path, requestJSON);
			System.out.println("**** WebhookFacadeImpl.processRequest()");

			//Call WebhookService to retrieve model for the provided path.
			WebhookModel webhookModel;
			try {
				webhookModel = webhookService.getwebhookByPath(path);
			}
			catch (final ModelNotFoundException mnfe) {
				final String errorMessage = "No model found for the webhook path:" + path;
				LOG.error(errorMessage, mnfe);
				responseDTO.setErrorCode(2);
				responseDTO.setErrorMessage(errorMessage);
				return;
			}

			if(webhookModel == null) {
				final String errorMessage = "Model is null for the webhook path:" + path;
				LOG.error(errorMessage, path);
				responseDTO.setErrorCode(3);
				responseDTO.setErrorMessage(errorMessage);
				return;
			}

			System.out.println("Retrieved Webhook, name:" + webhookModel.getName());

			LOG.debug("Retrieved Webhook. Name:{}, Path:{}", webhookModel.getName(), webhookModel.getPath());
			LOG.debug("Method:{}, Script:[{}]", webhookModel.getMethod(), webhookModel.getScript());

			//Invoke Groovy passing the script, JSON and response DTO.
			final String[] arguments = new String[] { requestJSON };
			final Object returnValue = groovyService.executeGroovy(webhookModel.getScript(), arguments);

			if (returnValue != null) {
				responseDTO.setWebhookResponse(returnValue.toString());
			}
		}
		finally {
			LOG.debug("Exiting WebhookFacadeImpl.processRequest()");
		}


	}








}

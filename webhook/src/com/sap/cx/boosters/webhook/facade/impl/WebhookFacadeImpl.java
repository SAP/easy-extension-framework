/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.facade.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;
import com.sap.cx.boosters.webhook.facade.WebhookFacade;
import com.sap.cx.boosters.webhook.model.WebhookModel;
import com.sap.cx.boosters.webhook.service.WebhookService;

/**
 *
 */
@Component("webhookFacade")
public class WebhookFacadeImpl implements WebhookFacade {

	private static final Logger LOG = LoggerFactory.getLogger(WebhookFacadeImpl.class);

	@Autowired
	private WebhookService webhookService;

	@Override
	public void processRequest(final String path, final JsonNode jsonNode, final ProcessResponseWsDTO responseDTO) {

		try {
			LOG.debug("Entering WebhookFacadeImpl.processRequest(), path:{}, jsonObject:{}", path, jsonNode);
			System.out.println("**** WebhookFacadeImpl.processRequest()");


			//HARDCODED FOR TESTING. TO BE REMOVED. ###########
//			final WebhookModel webhookModel = webhookService.getwebhookByPath("/paymentsuccess");
//			if(webhookModel == null) {
//				System.err.println("Model is null!");
//			}

			//HARDCODED FOR TESTING. TO BE REMOVED. ###########

			//Call WebhookService to retrieve model for the provided path.
			final WebhookModel webhookModel = webhookService.getwebhookByPath(path);
			if(webhookModel == null) {
				System.err.println("Model is null!");
			}

			System.out.println("Retrieved Webhook, name:" + webhookModel.getName());

			LOG.debug("Retrieved Webhook. Name:{}, Path:{}", webhookModel.getName(), webhookModel.getPath());
			LOG.debug("Method:{}, Script:[{}]", webhookModel.getMethod(), webhookModel.getScript());

			//TODO: Invoke Groovy passing the script, JSON and response DTO.

		}
		finally {
			LOG.debug("Exiting WebhookFacadeImpl.processRequest()");
		}


	}








}

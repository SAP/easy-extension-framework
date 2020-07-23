/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;
import com.sap.cx.boosters.webhook.model.WebhookModel;


public interface WebhookService {

	String getHybrisLogoUrl(String logoCode);

	void createLogo(String logoCode);

	/**
	 * Accepts the path and data in JSON object, verifies the path and invokes
	 * the Groovy script associated with this Webhook.
	 *
	 * @param path
	 *           specifies the webhook path
	 * @param jsonObject
	 *           contains the request data
	 * @param responseDTO
	 *           contains the response
	 *
	 */
	void processRequest(String path, JsonNode jsonObject, ProcessResponseWsDTO responseDTO);

	/**
	 * Get Webhook for the given path
	 *
	 * @param path
	 * @return WebhookModel
	 */
	WebhookModel getwebhookByPath(String path);
}

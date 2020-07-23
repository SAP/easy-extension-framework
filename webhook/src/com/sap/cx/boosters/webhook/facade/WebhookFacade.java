/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.facade;

import com.fasterxml.jackson.databind.JsonNode;
import com.sap.cx.boosters.webhook.dto.ProcessResponseWsDTO;


/**
 *
 */
public interface WebhookFacade {

	/**
	 *
	 */
	void processRequest(String path, JsonNode jsonNode, ProcessResponseWsDTO responseDTO);

}

/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.service;

import java.util.List;
import java.util.Map;

import com.sap.cx.boosters.webhook.model.WebhookModel;


public interface WebhookService {

	WebhookModel getWebhookByPathAndMethod(String path, String method);

	List<WebhookModel> getWebhooksByPath(String path);

	Map<String, Object> execute(String script, Map<String, Object> ctx);
	
}

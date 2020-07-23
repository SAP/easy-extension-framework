/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.dao;

import de.hybris.platform.servicelayer.internal.dao.Dao;

import com.sap.cx.boosters.webhook.model.WebhookModel;


/**
 *
 */
public interface WebhookDao extends Dao {

	/**
	 * Get Webhook by path
	 *
	 * @param path
	 * @return WebhookModel
	 */
	public WebhookModel getWebhookByPath(final String path);
}

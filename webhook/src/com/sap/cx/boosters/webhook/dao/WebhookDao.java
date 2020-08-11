/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.dao;

import de.hybris.platform.servicelayer.internal.dao.Dao;

import java.util.List;

import com.sap.cx.boosters.webhook.model.WebhookModel;


/**
 *
 */
public interface WebhookDao extends Dao {

	List<WebhookModel> getWebhooksByPath(String path);

	WebhookModel getWebhookByPathAndMethod(String path, String method);

}

/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.dao.impl;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.internal.dao.AbstractItemDao;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.sap.cx.boosters.webhook.dao.WebhookDao;
import com.sap.cx.boosters.webhook.model.WebhookModel;

/**
 *
 */
@Component("webhookDao")
public class WebhookDaoImpl extends AbstractItemDao implements WebhookDao {

	private static final String FIND_WEBHOOK_BY_PATH_QUERY = "SELECT {" +
			WebhookModel.PK + "} FROM {" + WebhookModel._TYPECODE + "} WHERE {" + WebhookModel.PATH
			+ "} = ?path";
	
	private static final String FIND_WEBHOOK_BY_PATH_AND_METHOD_QUERY = "SELECT {" +
			WebhookModel.PK + "} FROM {" + WebhookModel._TYPECODE + "} WHERE {" + WebhookModel.PATH
			+ "} = ?path AND {" + WebhookModel.METHOD + "} = ?method";

	@Autowired
	private FlexibleSearchService flexibleSearchService;

	@Override
	public List<WebhookModel> getWebhooksByPath(final String path) {

		validateParameterNotNull(path, "Path must not be null");

		final Map<String, Object> queryParams = new HashMap<String, Object>();
		queryParams.put("path", path);

		final FlexibleSearchQuery flexibleSearchQuery = new FlexibleSearchQuery(
				FIND_WEBHOOK_BY_PATH_QUERY, queryParams);
		
		return flexibleSearchService.<WebhookModel> search(flexibleSearchQuery).getResult();
	}
	
	@Override
	public WebhookModel getWebhookByPathAndMethod(final String path, final String method) {

		validateParameterNotNull(path, "Path must not be null");
		validateParameterNotNull(method, "Method must not be null");

		final Map<String, Object> queryParams = new HashMap<String, Object>();
		queryParams.put("path", path);
		queryParams.put("method", method);

		final FlexibleSearchQuery flexibleSearchQuery = new FlexibleSearchQuery(
				FIND_WEBHOOK_BY_PATH_AND_METHOD_QUERY, queryParams);
		
		try {
			return flexibleSearchService.searchUnique(flexibleSearchQuery);
		} catch (ModelNotFoundException mnfe)
		{
			return null;
		}
		
	}	

}

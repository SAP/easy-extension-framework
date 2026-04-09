/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.service.impl;

import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.security.PrincipalModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.user.UserService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sap.cx.boosters.easy.easybackoffice.model.EasyBackofficeConfigurationModel;
import com.sap.cx.boosters.easy.easybackoffice.service.EasyBackofficeService;

import groovy.json.JsonSlurper;


public class DefaultEasyBackofficeService implements EasyBackofficeService
{
	// Note: space before ORDER BY is required to avoid malformed query
	private static final String CONFIGURATION_QUERY = "SELECT {ebc." + ItemModel.PK + "} FROM {"
			+ EasyBackofficeConfigurationModel._TYPECODE
			+ " AS ebc LEFT JOIN EasyBackofficeConfigurationPrincipalRel AS ebcprel ON {ebc." + ItemModel.PK
			+ "} = {ebcprel.source}}" + " WHERE {ebcprel.target} IS NULL" + " OR {ebcprel.target} IN (?principals)"
			+ " ORDER BY {" + EasyBackofficeConfigurationModel.PRIORITY + "}";

	private FlexibleSearchService flexibleSearchService;
	private UserService userService;

	@Override
	public Map<String, Object> getConfiguration()
	{
		final UserModel currentUser = userService.getCurrentUser();
		final Collection<PrincipalModel> principals = new ArrayList<>();
		principals.add(currentUser);
		principals.addAll(currentUser.getAllGroups());
		final Map<String, Object> queryParameters = new HashMap<>();
		queryParameters.put("principals", principals);

		final List<EasyBackofficeConfigurationModel> backofficeConfigurations = flexibleSearchService
				.<EasyBackofficeConfigurationModel> search(CONFIGURATION_QUERY, queryParameters).getResult();
		final JsonSlurper slurper = new JsonSlurper();

		return backofficeConfigurations.stream()
				.map(config -> {
					@SuppressWarnings("unchecked")
					final Map<String, Object> parsed = (Map<String, Object>) slurper.parseText(config.getConfiguration());
					return parsed;
				})
				.reduce(new HashMap<>(), DefaultEasyBackofficeService::mergeMaps);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> mergeMaps(final Map<String, Object> lowPriority, final Map<String, Object> highPriority)
	{
		if (lowPriority == null && highPriority == null)
		{
			return new HashMap<>();
		}
		else if (highPriority == null || highPriority.isEmpty())
		{
			return lowPriority;
		}
		else if (lowPriority == null || lowPriority.isEmpty())
		{
			return highPriority;
		}

		highPriority.forEach((key, newValue) -> {
			final Object currentValue = lowPriority.get(key);

			if (currentValue == null || newValue == null)
			{
				lowPriority.put(key, newValue);
			}
			else if (currentValue instanceof Map && newValue instanceof Map)
			{
				// Recursive merge: result must be put back since lowPriority sub-map may be replaced
				lowPriority.put(key, mergeMaps((Map<String, Object>) currentValue, (Map<String, Object>) newValue));
			}
			else
			{
				lowPriority.put(key, newValue);
			}
		});


		return lowPriority;
	}

	public void setFlexibleSearchService(final FlexibleSearchService flexibleSearchService)
	{
		this.flexibleSearchService = flexibleSearchService;
	}

	public void setUserService(final UserService userService)
	{
		this.userService = userService;
	}
}

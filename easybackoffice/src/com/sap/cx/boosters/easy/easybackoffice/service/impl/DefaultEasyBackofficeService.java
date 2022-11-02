/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.service.impl;

import de.hybris.platform.servicelayer.search.FlexibleSearchService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sap.cx.boosters.easy.easybackoffice.model.EasyBackofficeConfigurationModel;
import com.sap.cx.boosters.easy.easybackoffice.service.EasyBackofficeService;

import groovy.json.JsonSlurper;


public class DefaultEasyBackofficeService implements EasyBackofficeService
{

	private static final String CONFIGURATION_QUERY = "SELECT {pk} FROM {EasyBackofficeConfiguration} ORDER BY {priority}";

	private FlexibleSearchService flexibleSearchService;

	@Override
	public Map<String, Object> getMergedConfiguration()
	{
		final List<EasyBackofficeConfigurationModel> backofficeConfigurations = flexibleSearchService
				.<EasyBackofficeConfigurationModel> search(CONFIGURATION_QUERY).getResult();
		final JsonSlurper slurper = new JsonSlurper();

		return backofficeConfigurations.stream().map(config -> (Map<String, Object>) slurper.parseText(config.getConfiguration()))
				.reduce(new HashMap<>(), DefaultEasyBackofficeService::mergeMaps);
	}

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

		highPriority.entrySet().stream().forEach(entrySet -> {
			final String key = entrySet.getKey();
			final Object newValue = entrySet.getValue();
			final Object currentValue = lowPriority.get(key);

			if (currentValue == null || newValue == null)
			{
				lowPriority.put(key, newValue);
			}
			else if (currentValue instanceof Map && newValue instanceof Map)
			{
				mergeMaps((Map<String, Object>) currentValue, (Map<String, Object>) newValue);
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
}

/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.cronjob.interceptor;

import de.hybris.platform.servicelayer.interceptor.InterceptorContext;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import de.hybris.platform.servicelayer.interceptor.ValidateInterceptor;

import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import com.sap.cx.boosters.easy.core.exception.EasyCronJobValidationFailedInterceptorException;
import com.sap.cx.boosters.easy.core.model.EasyCronJobModel;

import groovy.json.JsonException;
import groovy.json.JsonOutput;
import groovy.json.JsonSlurper;


public class EasyCronJobValidateInterceptor implements ValidateInterceptor<EasyCronJobModel>
{
	private static final JsonSlurper JSONSLURPER = new JsonSlurper();

	public void onValidate(final EasyCronJobModel easyCronJob, final InterceptorContext ctx) throws InterceptorException
	{
		final String jsonConfiguration = easyCronJob.getConfiguration();

		if (StringUtils.isNotBlank(jsonConfiguration))
		{
			try
			{
				final String prettyJson = JsonOutput.prettyPrint(jsonConfiguration);
				final Object configuration = JSONSLURPER.parseText(prettyJson);
				if (!(configuration instanceof Map))
				{
					throw new EasyCronJobValidationFailedInterceptorException(
							"EasyCronjob.configuration couldn't be converted into a configuration object");
				}
			}
			catch (final JsonException jsonException)
			{
				throw new EasyCronJobValidationFailedInterceptorException("EasyCronjob.configuration is not have a valid JSON format",
						jsonException);
			}
		}

	}
}

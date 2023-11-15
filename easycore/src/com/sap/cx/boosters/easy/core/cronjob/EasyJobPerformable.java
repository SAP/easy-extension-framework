/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.cronjob;

import de.hybris.platform.servicelayer.cronjob.AbstractJobPerformable;
import de.hybris.platform.servicelayer.cronjob.PerformResult;

import java.util.Map;

import com.sap.cx.boosters.easy.core.model.EasyCronJobModel;

import groovy.json.JsonSlurper;


public abstract class EasyJobPerformable extends AbstractJobPerformable<EasyCronJobModel>
{
	private static final JsonSlurper JSONSLURPER = new JsonSlurper();

	protected abstract PerformResult performInternal(EasyCronJobModel cronJob, Map configuration);

	@Override
	public PerformResult perform(final EasyCronJobModel cronJob)
	{
		final Object configuration = JSONSLURPER.parseText(cronJob.getConfiguration());
		if (!(configuration instanceof Map))
		{
			throw new RuntimeException("EasyCronjob.configuration couldn't be converted into a configuration object");
		}

		return performInternal(cronJob, (Map) configuration);
	}

	@Override
	public boolean isAbortable()
	{
		return true;
	}
}
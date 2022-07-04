/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core;

import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.service.EasyExtensionService;


/**
 *
 */
public class EasyExecuteOnStartup
{
	private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

	private final Tenant currentTenant;
	private final EasyExtensionService easyExtensionService;

	public EasyExecuteOnStartup(final Tenant currentTenant, final EasyExtensionService easyExtensionService)
	{
		this.currentTenant = currentTenant;
		this.easyExtensionService = easyExtensionService;
	}

	public void execute() throws Exception
	{
		Registry.registerTenantListener(new EasyCoreTenantListener(currentTenant, easyExtensionService));
	}

}

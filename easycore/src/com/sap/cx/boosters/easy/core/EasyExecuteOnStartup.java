/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.servicelayer.config.ConfigurationService;


/**
 *
 */
public class EasyExecuteOnStartup
{
	private final Tenant currentTenant;
	private final EasyExtensionService easyExtensionService;

	private final ConfigurationService configurationService;

	public EasyExecuteOnStartup(final Tenant currentTenant, final EasyExtensionService easyExtensionService,
								final ConfigurationService configurationService)
	{
		this.currentTenant = currentTenant;
		this.easyExtensionService = easyExtensionService;
		this.configurationService = configurationService;
	}

	public void execute()
	{
		Registry.registerTenantListener(new EasyCoreTenantListener(currentTenant, easyExtensionService, configurationService));
	}

}

/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core;

import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.type.TypeService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyTestBeanService;


/**
 *
 */
public class EasyExecuteOnStartup
{
	private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

	private final Tenant currentTenant;
	private final TypeService typeService;
	private final EasyExtensionService easyExtensionService;
	private final EasyTestBeanService easyTestBeanService;

	public EasyExecuteOnStartup(final Tenant currentTenant, final TypeService typeService,
			final EasyExtensionService easyExtensionService, final EasyTestBeanService easyTestBeanService)
	{
		this.currentTenant = currentTenant;
		this.typeService = typeService;
		this.easyExtensionService = easyExtensionService;
		this.easyTestBeanService = easyTestBeanService;
	}

	public void execute() throws Exception
	{

		Registry.registerTenantListener(new TenantListener()
		{
			@Override
			public void afterTenantStartUp(final Tenant tenant)
			{
				if (currentTenant.equals(tenant))
				{
					try
					{
						LOG.info("Easy Core start");

						easyExtensionService.setApplicationContext(de.hybris.platform.core.Registry.getApplicationContext());
						easyExtensionService.reloadEasyExtensions();
						LOG.info("Easy Core start - " + easyTestBeanService.sayHello("Yannick"));
					}
					catch (final Exception e)
					{
						LOG.error("this should never happen", e);
					}
				}
			}

			@Override
			public void beforeTenantShutDown(final Tenant tenant)
			{
				if (currentTenant.equals(tenant))
				{
					//do shutdown stuff
				}
			}

			@Override
			public void afterSetActivateSession(final Tenant tenant)
			{
				//can't touch this
			}

			@Override
			public void beforeUnsetActivateSession(final Tenant tenant)
			{
				//can't touch this
			}
		});
	}

}

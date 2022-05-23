/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core;

import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.type.TypeService;

import java.io.IOException;
import java.util.Map;

import org.eclipse.jgit.api.errors.GitAPIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;


/**
 *
 */
public class EasyExecuteOnStartup
{
	private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

	private final Tenant currentTenant;
	private final TypeService typeService;
	private final EasyExtensionService easyExtensionService;
	private final GenericDao<RepositoryModel> repositoryDao;

	public EasyExecuteOnStartup(final Tenant currentTenant, final TypeService typeService,
			final EasyExtensionService easyExtensionService, final GenericDao<RepositoryModel> repositoryDao)
	{
		this.currentTenant = currentTenant;
		this.typeService = typeService;
		this.easyExtensionService = easyExtensionService;
		this.repositoryDao = repositoryDao;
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
					final boolean loadEasyExtensionsAtStartup = easyExtensionService.loadEasyExtensionsAtStartup();
					if (loadEasyExtensionsAtStartup)
					{
						LOG.info("Easy Core start");
						repositoryDao.find(Map.of(RepositoryModel.VALIDATED, Boolean.TRUE)).stream().forEach(ex -> {
							try
							{
								easyExtensionService.reloadEasyExtensions(ex.getCode());
							}
							catch (IOException | GitAPIException e)
							{
								LOG.error("this should never happen", e);
							}
						});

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

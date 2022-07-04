/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyCoreTenantListener implements TenantListener {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCoreTenantListener.class);
    public static final String EASY_REPOSITORY_SECRET = "easy.repository.secret";

    private final Tenant currentTenant;
    private final EasyExtensionService easyExtensionService;

    private final ConfigurationService configurationService;

    public EasyCoreTenantListener(final Tenant tenant, final EasyExtensionService easyExtensionService,
                                  final ConfigurationService configurationService){
        this.currentTenant = tenant;
        this.easyExtensionService = easyExtensionService;
        this.configurationService = configurationService;
    }

    @Override
    public void afterTenantStartUp(final Tenant tenant)
    {
        if (currentTenant.equals(tenant))
        {
            try
            {
                if (easyExtensionService.loadEasyExtensionsAtStartup())
                {
                    LOG.info("Easy Core start");
                    easyExtensionService.reloadEasyExtensions(configurationService.getConfiguration().getString(EASY_REPOSITORY_SECRET));
                }
            }
            catch (final EasyCoreException e)
            {
                LOG.debug("this should never happen", e);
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
}

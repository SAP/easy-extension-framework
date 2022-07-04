/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.EasyExecuteOnStartup;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyCoreTenantListener implements TenantListener {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

    private final Tenant currentTenant;
    private final EasyExtensionService easyExtensionService;

    public EasyCoreTenantListener(final Tenant tenant, final EasyExtensionService service){
        this.currentTenant = tenant;
        this.easyExtensionService = service;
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
                    easyExtensionService.reloadEasyExtensions(null);
                }
            }
            catch (final EasyCoreException e)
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
}

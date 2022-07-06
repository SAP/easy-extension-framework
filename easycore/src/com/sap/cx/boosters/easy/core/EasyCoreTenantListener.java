/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyCoreTenantListener implements TenantListener {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCoreTenantListener.class);
    private static final String MAIN = "main";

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
                    if(StringUtils.isNotEmpty(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL))) {
                        LOG.info("Reloading the easy extensions with startup...");
                        easyExtensionService.reloadEasyExtensions(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, MAIN));
                        LOG.info("Reloading the easy extensions completed.");
                    }else{
                        LOG.info("Easy extensions repository is not configured. Skipping the load of easy extensions on startup...");
                    }
                }
            }
            catch (final EasyCoreException e)
            {
                LOG.error("Error occurred while reloading the easy extensions. {}", e.getMessage());
                LOG.debug("Error occurred while reloading the easy extensions. Failed to load on startup!", e);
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

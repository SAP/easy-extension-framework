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
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyCoreTenantListener implements TenantListener {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCoreTenantListener.class);

    private final Tenant currentTenant;
    private final EasyExtensionService easyExtensionService;

    private final ConfigurationService configurationService;

    private final KeyGenerator easyExtensionDeploymentIdGenerator;

    public EasyCoreTenantListener(final Tenant tenant, final EasyExtensionService easyExtensionService,
                                  final ConfigurationService configurationService, final KeyGenerator easyExtensionDeploymentIdGenerator) {
        this.currentTenant = tenant;
        this.easyExtensionService = easyExtensionService;
        this.configurationService = configurationService;
        this.easyExtensionDeploymentIdGenerator = easyExtensionDeploymentIdGenerator;
    }

    @Override
    public void afterTenantStartUp(final Tenant tenant) {
        if (currentTenant.equals(tenant)) {
            try {
                processExtensionReload();
            } catch (final EasyCoreException e) {
                LOG.error("Error occurred while reloading the easy extensions. {}", e.getMessage());
                LOG.debug("Error occurred while reloading the easy extensions. Failed to load on startup!", e);
            }
        }
    }

    private void processExtensionReload() throws EasyCoreException {
        if (easyExtensionService.loadEasyExtensionsAtStartup()) {
            if (StringUtils.isNotEmpty(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL))) {
                LOG.info("Reloading the easy extensions with startup...");
                easyExtensionService.reloadEasyExtensions(configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET), easyExtensionDeploymentIdGenerator.generate().toString());
                LOG.info("Reloading the easy extensions completed.");
            } else {
                LOG.info("Easy extensions repository is not configured. Skipping the load of easy extensions on startup...");
            }
        }
    }

    @Override
    public void beforeTenantShutDown(final Tenant tenant) {
        //do shut down stuff
    }

    @Override
    public void afterSetActivateSession(final Tenant tenant) {
        //can't touch this
    }

    @Override
    public void beforeUnsetActivateSession(final Tenant tenant) {
        //can't touch this
    }
}

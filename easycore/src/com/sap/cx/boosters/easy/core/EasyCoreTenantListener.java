/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class EasyCoreTenantListener implements TenantListener {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCoreTenantListener.class);

    private final Tenant currentTenant;
    private final EasyExtensionService easyExtensionService;

    private final ConfigurationService configurationService;

    private final GenericDao<RepositoryModel> repositoryDao;

    public EasyCoreTenantListener(final Tenant tenant, final EasyExtensionService easyExtensionService,
                                  final ConfigurationService configurationService, final GenericDao<RepositoryModel> repositoryDao) {
        this.currentTenant = tenant;
        this.easyExtensionService = easyExtensionService;
        this.configurationService = configurationService;
        this.repositoryDao = repositoryDao;
    }

    @Override
    public void afterTenantStartUp(final Tenant tenant) {
        if (ServicelayerUtils.isSystemInitialized() && currentTenant.equals(tenant)) {
                processExtensionReload();
        }
    }

    private void processExtensionReload() {
        if (easyExtensionService.loadEasyExtensionsAtStartup()) {
            repositoryDao.find(Map.of(RepositoryModel.VALIDATED, Boolean.TRUE)).stream().forEach(repository -> {
                try
                {
                    easyExtensionService.reloadEasyExtensions(repository.getCode(), null);
                }
                catch (EasyCoreException exception)
                {
                    LOG.debug("Error while loading easy extensions at tenant startup for repository '{}'",
                            repository.getCode(), exception);
                    LOG.error("Error while loading easy extensions at tenant startup for repository '{}'",
                            repository.getCode());
                }
            });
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

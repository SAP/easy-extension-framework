/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * The type Easy core tenant listener.
 */
public class EasyCoreTenantListener implements TenantListener {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCoreTenantListener.class);

    private final Tenant currentTenant;
    private final EasyExtensionService easyExtensionService;

    private final GenericDao<EasyRepositoryModel> repositoryDao;

    /**
     * Instantiates a new Easy core tenant listener.
     *
     * @param tenant               the tenant
     * @param easyExtensionService the easy extension service
     * @param repositoryDao        the repository dao
     */
    public EasyCoreTenantListener(final Tenant tenant, final EasyExtensionService easyExtensionService,
                                  final GenericDao<EasyRepositoryModel> repositoryDao) {
        this.currentTenant = tenant;
        this.easyExtensionService = easyExtensionService;
        this.repositoryDao = repositoryDao;
    }

    @Override
    public void afterTenantStartUp(final Tenant tenant) {
        if (currentTenant.equals(tenant)) {
            processExtensionReload();
        }
    }

    private void processExtensionReload() {
        if (easyExtensionService.loadEasyExtensionsAtStartup()) {
            repositoryDao.find(Map.of(EasyRepositoryModel.VALIDATED, Boolean.TRUE)).forEach(repository -> {
                try {
                    EasyExtensionActionParameters parameters =
                            EasyExtensionActionParameters.instance()
                                    .withPullRepositoryEnabled(false)
                                    .withInitImpexEnabled(false)
                                    .withInitPropertiesEnabled(true)
                                    .withInitScriptEnabled(true)
                                    .withLoadBeansEnabled(true);

                    easyExtensionService.reloadEasyExtensions(parameters, repository.getCode());
                } catch (EasyCoreException exception) {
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

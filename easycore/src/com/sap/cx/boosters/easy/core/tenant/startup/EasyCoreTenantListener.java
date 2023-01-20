/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.tenant.startup;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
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
    private final EasyRepositoryService easyRepositoryService;

    private final GenericDao<EasyRepositoryModel> repositoryDao;

    /**
     * Instantiates a new Easy core tenant listener.
     *
     * @param tenant                the tenant
     * @param easyRepositoryService the easy repository service
     * @param repositoryDao         the repository dao
     */
    public EasyCoreTenantListener(final Tenant tenant, final EasyRepositoryService easyRepositoryService,
                                  final GenericDao<EasyRepositoryModel> repositoryDao) {
        this.currentTenant = tenant;
        this.easyRepositoryService = easyRepositoryService;
        this.repositoryDao = repositoryDao;
    }

    @Override
    public void afterTenantStartUp(final Tenant tenant) {
        if (currentTenant.equals(tenant)) {
            processExtensionReload();
        }
    }

    private void processExtensionReload() {
        repositoryDao.find(Map.of(EasyRepositoryModel.VALIDATED, Boolean.TRUE)).forEach(repository -> {
            try {
                EasyExtensionActionParameters parameters = getEasyExtensionActionParameters();
                easyRepositoryService.installExtensions(repository, parameters, true);
            } catch (EasyCoreException exception) {
                LOG.debug("Error while loading easy extensions at tenant startup for repository '{}'",
                        repository.getCode(), exception);
                LOG.error("Error while loading easy extensions at tenant startup for repository '{}'",
                        repository.getCode());
            }
        });
    }

    /**
     * Gets easy extension action parameters.
     *
     * @return the easy extension action parameters
     */
    protected EasyExtensionActionParameters getEasyExtensionActionParameters() {
        return EasyExtensionActionParameters.instance()
                .withStartup(true)
                .withPullRepositoryEnabled(false)
                .withInitImpexEnabled(false)
                .withInitPropertiesEnabled(true)
                .withInitScriptEnabled(true)
                .withLoadBeansEnabled(true);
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

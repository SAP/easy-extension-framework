/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.tenant.startup;

import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * The type Easy execute on startup.
 */
public class EasyExecuteOnStartup {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

    private Tenant currentTenant;

    private EasyRepositoryService easyRepositoryService;

    private boolean loadOnStartup;

    private GenericDao<EasyRepositoryModel> repositoryDao;

    /**
     * Execute.
     */
    public void execute() {
        if (ServicelayerUtils.isSystemInitialized() && loadOnStartup && !currentTenant.equals(Registry.getMasterTenant())) {
            LOG.info("Easy execute on startup is enabled only for master tenant...");
        } else {
            Registry.registerTenantListener(new EasyCoreTenantListener(currentTenant, easyRepositoryService, repositoryDao));
        }
    }

    /**
     * Sets current tenant.
     *
     * @param currentTenant the current tenant
     */
    public void setCurrentTenant(Tenant currentTenant) {
        this.currentTenant = currentTenant;
    }

    /**
     * Sets load on startup.
     *
     * @param loadOnStartup the load on startup
     */
    public void setLoadOnStartup(boolean loadOnStartup) {
        this.loadOnStartup = loadOnStartup;
    }

    /**
     * Sets repository dao.
     *
     * @param repositoryDao the repository dao
     */
    public void setRepositoryDao(GenericDao<EasyRepositoryModel> repositoryDao) {
        this.repositoryDao = repositoryDao;
    }

    /**
     * Sets easy repository service.
     *
     * @param easyRepositoryService the easy repository service
     */
    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }
}

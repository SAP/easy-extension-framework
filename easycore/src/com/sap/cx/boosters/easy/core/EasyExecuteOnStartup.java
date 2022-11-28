/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 *
 */
public class EasyExecuteOnStartup {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

    private Tenant currentTenant;

    private EasyExtensionService easyExtensionService;

    private boolean loadOnStartup;

    private GenericDao<RepositoryModel> repositoryDao;

    public void execute() {
        if (ServicelayerUtils.isSystemInitialized() && loadOnStartup && !currentTenant.equals(Registry.getMasterTenant())) {
            LOG.info("Easy execute on startup is enabled only for master tenant...");
        } else {
            Registry.registerTenantListener(new EasyCoreTenantListener(currentTenant, easyExtensionService, repositoryDao));
        }
    }

    public void setCurrentTenant(Tenant currentTenant) {
        this.currentTenant = currentTenant;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setLoadOnStartup(boolean loadOnStartup) {
        this.loadOnStartup = loadOnStartup;
    }

    public void setRepositoryDao(GenericDao<RepositoryModel> repositoryDao) {
        this.repositoryDao = repositoryDao;
    }
}

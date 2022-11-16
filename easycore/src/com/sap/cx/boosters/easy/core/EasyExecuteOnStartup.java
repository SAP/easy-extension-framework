/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core;

import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 *
 */
public class EasyExecuteOnStartup {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

    private final Tenant currentTenant;

    private final EasyExtensionService easyExtensionService;

    private final ConfigurationService configurationService;

    private final boolean executeForMasterTenantOnly;

	private final GenericDao<RepositoryModel> repositoryDao;

    public EasyExecuteOnStartup(final Tenant currentTenant, final EasyExtensionService easyExtensionService,
                                final ConfigurationService configurationService,
								final boolean executeForMasterTenantOnly,
								final GenericDao<RepositoryModel> repositoryDao) {
        this.currentTenant = currentTenant;
        this.easyExtensionService = easyExtensionService;
        this.configurationService = configurationService;
        this.executeForMasterTenantOnly = executeForMasterTenantOnly;
		this.repositoryDao = repositoryDao;
    }

    public void execute() {
        if (executeForMasterTenantOnly && !currentTenant.equals(Registry.getMasterTenant())) {
            LOG.info("Easy execute on startup is enabled only for master tenant...");
        } else {
            Registry.registerTenantListener(new EasyCoreTenantListener(currentTenant, easyExtensionService, configurationService, repositoryDao));
        }
    }

}

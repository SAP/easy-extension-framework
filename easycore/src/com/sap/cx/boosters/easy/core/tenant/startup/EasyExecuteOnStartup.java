/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.tenant.startup;

import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantListener;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * The type Easy execute on tenant startup.
 */
public class EasyExecuteOnStartup {

    /**
     * The logger constant for {@link EasyExecuteOnStartup}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExecuteOnStartup.class);

    /**
     * The instance of {@link EasyInstaller}
     */
    private EasyInstaller easyInstaller;

    /**
     * Executed easy extensions re-installation tenant startup.
     */
    public void execute() {
        if (ServicelayerUtils.isSystemNotInitialized()) {
            LOG.info("System is not initialized. Skipping ...");
        } else {
            Registry.registerTenantListener(new TenantListener() {
                @Override
                public void afterTenantStartUp(Tenant tenant) {
                    easyInstaller.reinstallOnStartup();
                }

                @Override
                public void beforeTenantShutDown(Tenant tenant) {
                    LOG.debug("No action required for before tenant shutdown.");
                }

                @Override
                public void afterSetActivateSession(Tenant tenant) {
                    LOG.debug("No action required for after set activate session.");
                }

                @Override
                public void beforeUnsetActivateSession(Tenant tenant) {
                    LOG.debug("No action required for before unset activate shutdown.");
                }
            });
        }
    }

    /**
     * Sets the instance of {@link EasyInstaller}
     *
     * @param easyInstaller the easyInstaller
     */
    public void setEasyInstaller(EasyInstaller easyInstaller) {
        this.easyInstaller = easyInstaller;
    }
}

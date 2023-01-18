/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;


/**
 * The type Easy ext redeploy listener.
 */
public class EasyExtensionInstallerEventListener extends AbstractEventListener<EasyExtensionEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private EasyRepositoryService easyRepositoryService;

    private EasyExtensionService easyExtensionService;

    private ClusterService clusterService;

    /**
     * This method is called by and processes the given event.
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyExtensionEvent event) {
        if (clusterService.isClusteringEnabled() && event.getClusterId() == clusterService.getClusterId()) {
            return;
        }
        try {
            if (event.getEventType().equals(EasyEventType.UPDATE_REPOSITORY)) {
                easyRepositoryService.updateRepository(event.getRepoCode());
            } else if (event.getEventType() == EasyEventType.INSTALL_EXTENSION) {
                EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                        .withInitImpexEnabled(true).withInitScriptEnabled(true).withInitPropertiesEnabled(true)
                        .withLoadBeansEnabled(true).withGlobalEventId(event.getGlobalDeploymentId())
                        .withUserId(event.getEventOwner());
                easyExtensionService.installExtension(event.getRepoCode(), event.getExtensionId(), parameters);
            } else if (event.getEventType() == EasyEventType.UNINSTALL_EXTENSION) {
                EasyExtensionActionParameters parameters =
                        EasyExtensionActionParameters.instance().withUninstall(true)
                                .withGlobalEventId(event.getGlobalDeploymentId())
                                .withUserId(event.getEventOwner());
                easyExtensionService.uninstallExtension(event.getRepoCode(), event.getExtensionId(), parameters);
            } else {
                throw new UnsupportedOperationException("Unknown event");
            }
        } catch (final Exception ex) {
            LOG.error("Error occurred while executing redeploy listener!", ex);
        }
    }

    @Override
    public void setClusterService(ClusterService clusterService) {
        super.setClusterService(clusterService);
        this.clusterService = clusterService;
    }

    public void setEasyRepositoryService(EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }
}

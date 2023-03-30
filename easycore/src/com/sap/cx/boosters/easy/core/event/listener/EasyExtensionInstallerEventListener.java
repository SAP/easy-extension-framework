/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;


/**
 * The implementation class to listen to the {@link EasyExtensionEvent} and perform the respective task base on the type
 * of event ({@link EasyEventType})
 */
public class EasyExtensionInstallerEventListener extends AbstractEventListener<EasyExtensionEvent> {

    /**
     * The Logger constant for {@link EasyExtensionInstallerEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private EasyInstaller easyInstaller;

    /**
     * The instance of {@link ClusterService}
     */
    private ClusterService clusterService;

    /**
     * listens the {@link EasyExtensionEvent} and processes the event to perform one of the following tasks:
     * <ul>
     *     <li>update the repository from the remote location</li>
     *     <li>install/update an extension</li>
     *     <li>uninstall an extension</li>
     * </ul>
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyExtensionEvent event) {
        EasyEventType eventType = event.getEventType();
        LOG.debug("Processing the easy extension event of type '{}' ", eventType);
        if (clusterService.isClusteringEnabled() && event.getClusterId() == clusterService.getClusterId()) {
            LOG.debug("Easy extension event was published from this node only. Skipping execution ...");
            return;
        }
        try {
            if (eventType.equals(EasyEventType.UPDATE_REPOSITORY)) {
                easyInstaller.updateRepositoryOnCurrentNode(event.getRepoCode());
            } else if (eventType == EasyEventType.INSTALL_EXTENSION) {
                EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance()
                        .withInitScriptEnabled(true).withInitPropertiesEnabled(true)
                        .withLoadBeansEnabled(true).withGlobalEventId(event.getGlobalDeploymentId())
                        .withUserId(event.getEventOwner());
                easyInstaller.install(event.getRepoCode(), event.getExtensionId(), parameters);
            } else if (eventType == EasyEventType.UNINSTALL_EXTENSION) {
                EasyExtensionActionParameters parameters =
                        EasyExtensionActionParameters.instance().withUninstall(true)
                                .withGlobalEventId(event.getGlobalDeploymentId())
                                .withUserId(event.getEventOwner());
                easyInstaller.uninstall(event.getRepoCode(), event.getExtensionId(), parameters);
            } else {
                LOG.error("Cannot recognize the Easy Extension Event '{}'", event);
                throw new UnsupportedOperationException("Unknown event");
            }
        } catch (final Exception ex) {
            LOG.error("Error occurred while executing redeploy listener!", ex);
        }
        LOG.debug("Processed the easy extension event of type '{}' ", eventType);
    }

    @Override
    public void setClusterService(ClusterService clusterService) {
        super.setClusterService(clusterService);
        this.clusterService = clusterService;
    }

    public void setEasyInstaller(EasyInstaller easyInstaller) {
        this.easyInstaller = easyInstaller;
    }
}

/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;


/**
 * The implementation class to listen to the {@link EasyStartupEvent} and perform the respective task base on the type
 * of event ({@link EasyEventType})
 */
public class EasyStartupEventListener extends AbstractEventListener<EasyStartupEvent> {

    /**
     * The Logger constant for {@link EasyStartupEventListener}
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
    protected void onEvent(final EasyStartupEvent event) {
        LOG.debug("Processing the easy startup event..");
        if (clusterService.isClusteringEnabled() && event.getClusterId() == clusterService.getClusterId()) {
            LOG.debug("Easy startup event was published from this node only. Skipping execution ...");
            return;
        }
        try {
            easyInstaller.reinstallOnStartup(EasyExtensionActionParameters.instance().withStartup(true));
        } catch (final Exception ex) {
            LOG.error("Error occurred while executing startup event listener!", ex);
        }
        LOG.debug("Processed the easy startup event.");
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

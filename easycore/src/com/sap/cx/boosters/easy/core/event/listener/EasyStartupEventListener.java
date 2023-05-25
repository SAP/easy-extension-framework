/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;


/**
 * The implementation class to listen to the {@link EasyStartupEvent} to reinstall all installed extensions on startup
 */
public class EasyStartupEventListener extends AbstractEventListener<EasyStartupEvent> {

    /**
     * The Logger constant for {@link EasyStartupEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private EasyInstaller easyInstaller;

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
        try {
            easyInstaller.reinstallOnStartup();
        } catch (final Exception ex) {
            LOG.error("Error occurred while executing startup event listener!", ex);
        }
        LOG.debug("Processed the easy startup event.");
    }

    public void setEasyInstaller(EasyInstaller easyInstaller) {
        this.easyInstaller = easyInstaller;
    }
}

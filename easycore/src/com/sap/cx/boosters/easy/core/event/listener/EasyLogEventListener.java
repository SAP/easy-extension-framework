/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;


/**
 * The implementation class to listen to the {@link EasyStartupEvent} to reinstall all installed extensions on startup
 */
public class EasyLogEventListener extends AbstractEventListener<EasyLogEvent> {

    /**
     * The Logger constant for {@link EasyLogEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    /**
     * listens the {@link EasyLogEvent} and processes the event to perform one of the following tasks:
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyLogEvent event) {
        LOG.debug("Processing the easy startup event..");
        LOG.debug("Processed the easy startup event.");
    }

    public void setEasyLocalEventGenericDao(GenericDao<EasyLocalEventModel> easyLocalEventGenericDao) {
        this.easyLocalEventGenericDao = easyLocalEventGenericDao;
    }
}

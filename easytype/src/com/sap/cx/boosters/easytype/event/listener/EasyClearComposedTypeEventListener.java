/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.event.listener;

import com.sap.cx.boosters.easytype.event.EasyClearComposedTypeEvent;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;


/**
 * The implementation class to listen to the {@link EasyClearComposedTypeEvent} and perform the respective task
 */
public class EasyClearComposedTypeEventListener extends AbstractEventListener<EasyClearComposedTypeEvent> {

    /**
     * The Logger constant for {@link EasyClearComposedTypeEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    /**
     * The instance of {@link EasyTypePersistenceService}
     */
    private EasyTypePersistenceService easyTypePersistenceService;

    /**
     * listens the {@link EasyClearComposedTypeEvent} and processes the event to clear the composed type from persistent manager to ensure it can reload.
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyClearComposedTypeEvent event) {
        LOG.info("Processing clear composed type event for type '{}' ", event.getTypeCode());
        easyTypePersistenceService.clearComposedTypeOnThisNode(event.getTypeCode());

        LOG.info("Processed clear composed type event for type '{}' ", event.getTypeCode());
    }

    public void setEasyTypePersistenceService(final EasyTypePersistenceService easyTypePersistenceService) {
        this.easyTypePersistenceService = easyTypePersistenceService;
    }
}

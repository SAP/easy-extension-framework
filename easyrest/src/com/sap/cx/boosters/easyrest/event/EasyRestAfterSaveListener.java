/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.event;

import com.sap.cx.boosters.easyrest.constants.EasyRestConstants;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.tx.AfterSaveEvent;
import de.hybris.platform.tx.AfterSaveListener;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collection;

/**
 * This is an AfterSaveListener listener for EasyRest type code that publishes an <i>EasyRestClearCacheEvent</i> event
 * to clear EasyRest caches
 *
 * @author Yannick Robin
 */
public class EasyRestAfterSaveListener implements AfterSaveListener {

    @Autowired
    private EventService eventService;

    @Override
    public void afterSave(final Collection<AfterSaveEvent> events) {
        for (final AfterSaveEvent event : events) {
            final var pk = event.getPk();
            if (pk.getTypeCode() == EasyRestConstants.ITEM_TYPE_CODE_EASYREST) {
                eventService.publishEvent(new EasyRestRequestToClearCacheEvent(pk));
            }
        }
    }

}

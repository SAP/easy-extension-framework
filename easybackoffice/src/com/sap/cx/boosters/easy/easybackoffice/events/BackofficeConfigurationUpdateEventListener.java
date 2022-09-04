/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.events;

import com.hybris.backoffice.events.DefaultBackofficeEventSender;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public class BackofficeConfigurationUpdateEventListener extends AbstractEventListener<BackofficeConfigurationUpdateEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(BackofficeConfigurationUpdateEventListener.class);

    @Override
    protected void onEvent(BackofficeConfigurationUpdateEvent backofficeConfigurationUpdateEvent) {
        validateParameterNotNull(backofficeConfigurationUpdateEvent, "event cannot be null");

        String configurationPath = backofficeConfigurationUpdateEvent.getConfigurationPath();

        validateParameterNotNull(configurationPath, "configuration path cannot be null");

        LOG.info("Backoffice configuration path is: {}", configurationPath);

        getBackofficeEventSender().sendEvent(backofficeConfigurationUpdateEvent);
        LOG.info("Backoffice configuration event is dispatched to be processed by cockpit event listener.");
    }

    public DefaultBackofficeEventSender getBackofficeEventSender() {
        throw new UnsupportedOperationException("Please define in the spring configuration a <lookup-method> for getBackofficeEventSender().");
    }

}

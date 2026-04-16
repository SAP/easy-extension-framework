/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.events;

import com.hybris.backoffice.events.AbstractBackofficeEventListener;

/**
 * Event listener for backoffice configuration update events.
 * Callbacks can be registered by calling {@code registerCallback()} on this listener.
 */
public class BackofficeConfigurationUpdateEventListener extends AbstractBackofficeEventListener<BackofficeConfigurationUpdateEvent> {
    // Callbacks are registered by DefaultBackofficeConfigUpdateService during initialization
}

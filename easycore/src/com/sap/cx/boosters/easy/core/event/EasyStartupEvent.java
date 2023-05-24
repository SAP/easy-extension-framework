/*
 * ----------------------------------------------------------------
 * --- WARNING: THIS FILE IS GENERATED AND WILL BE OVERWRITTEN!
 * --- Generated at 24 May 2023, 19:04:34
 * ----------------------------------------------------------------
 *
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event;

import de.hybris.platform.servicelayer.event.ClusterAwareEvent;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;

import java.io.Serializable;

/**
 * The cluster aware event to reinstall easy extensions across cluster on startup.
 */
public class EasyStartupEvent extends AbstractEvent implements ClusterAwareEvent {

    public EasyStartupEvent() {
        super();
    }

    public EasyStartupEvent(final Serializable source) {
        super(source);
    }

    @Override
    public boolean canPublish(final PublishEventContext publishEventContext) {
        return null == publishEventContext || publishEventContext.getSourceNodeId() != publishEventContext.getTargetNodeId();
    }

}

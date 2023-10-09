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

/**
 * The cluster aware event to update easy extensions across cluster
 */
public class EasyExtensionEvent extends AbstractEvent implements ClusterAwareEvent {

    private String eventId;

    private boolean localNodeOnly = true;

    public EasyExtensionEvent() {
        super();
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public boolean isLocalNodeOnly() {
        return localNodeOnly;
    }

    public void setLocalNodeOnly(boolean localNodeOnly) {
        this.localNodeOnly = localNodeOnly;
    }

    @Override
    public boolean canPublish(final PublishEventContext publishEventContext) {
        if (isLocalNodeOnly()) {
            return null == publishEventContext || publishEventContext.getSourceNodeId() == publishEventContext.getTargetNodeId();
        } else {
            return null == publishEventContext || publishEventContext.getSourceNodeId() != publishEventContext.getTargetNodeId();
        }

    }
}

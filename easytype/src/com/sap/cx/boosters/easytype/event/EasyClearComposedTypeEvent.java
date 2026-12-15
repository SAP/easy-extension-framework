/*
 * ----------------------------------------------------------------
 * --- WARNING: THIS FILE IS GENERATED AND WILL BE OVERWRITTEN!
 * --- Generated at 24 May 2023, 19:04:34
 * ----------------------------------------------------------------
 *
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.event;

import de.hybris.platform.servicelayer.event.ClusterAwareEvent;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;

/**
 * The cluster aware event to clear a composed type across cluster
 */
public class EasyClearComposedTypeEvent extends AbstractEvent implements ClusterAwareEvent {

    private String typeCode;

    private boolean localNodeOnly = true;

    public EasyClearComposedTypeEvent() {
        super();
    }

    public String getTypeCode() {
        return this.typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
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

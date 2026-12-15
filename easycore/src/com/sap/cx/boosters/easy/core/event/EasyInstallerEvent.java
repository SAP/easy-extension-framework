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
import org.apache.commons.collections4.CollectionUtils;

/**
 * The cluster aware event for easy installer event
 */
public class EasyInstallerEvent extends AbstractEvent implements ClusterAwareEvent {

    private final String eventId;

    private final String masterNodeGroup;

    public EasyInstallerEvent(String masterNodeGroup, String eventId) {
        super();
        this.masterNodeGroup = masterNodeGroup;
        this.eventId = eventId;
    }

    @Override
    public boolean canPublish(final PublishEventContext publishEventContext) {
        // If a master node group is assigned to the event then publish it to the nodes belonging to the master node, otherwise publish it to the current node
        if (null != this.getMasterNodeGroup()) {
            return null == publishEventContext || CollectionUtils.containsAny(publishEventContext.getTargetNodeGroups(), this.getMasterNodeGroup());
        } else {
            return null == publishEventContext || publishEventContext.getSourceNodeId() == publishEventContext.getTargetNodeId();
        }
    }

    public String getEventId() {
        return eventId;
    }

    public String getMasterNodeGroup() {
        return masterNodeGroup;
    }
}

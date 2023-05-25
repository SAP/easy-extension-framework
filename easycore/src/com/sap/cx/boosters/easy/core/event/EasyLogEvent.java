/*
 * ----------------------------------------------------------------
 * --- WARNING: THIS FILE IS GENERATED AND WILL BE OVERWRITTEN!
 * --- Generated at 24 May 2023, 19:04:34
 * ----------------------------------------------------------------
 *
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event;

import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import de.hybris.platform.servicelayer.event.ClusterAwareEvent;
import de.hybris.platform.servicelayer.event.PublishEventContext;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;

import java.io.Serializable;

/**
 * The cluster aware event to update easy extensions across cluster
 */
public class EasyLogEvent extends AbstractEvent implements ClusterAwareEvent {

    private String eventId;

    private EasyEventTask task;

    private String message;

    private Throwable exception;

    public EasyLogEvent() {
        super();
    }

    public EasyLogEvent(final Serializable source) {
        super(source);
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    @Override
    public boolean canPublish(final PublishEventContext publishEventContext) {
        return null == publishEventContext || publishEventContext.getSourceNodeId() == publishEventContext.getTargetNodeId();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EasyLogEvent that)) return false;

        return getEventId().equals(that.getEventId());
    }

    @Override
    public int hashCode() {
        return getEventId().hashCode();
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Throwable getException() {
        return exception;
    }

    public void setException(Throwable exception) {
        this.exception = exception;
    }

    public void setTask(EasyEventTask task) {
        this.task = task;
    }

    public EasyEventTask getTask() {
        return task;
    }
}

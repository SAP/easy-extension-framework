/*
 * ----------------------------------------------------------------
 * --- WARNING: THIS FILE IS GENERATED AND WILL BE OVERWRITTEN!
 * --- Generated at 24 May 2023, 19:04:34
 * ----------------------------------------------------------------
 *
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.event;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import de.hybris.platform.servicelayer.event.events.AbstractEvent;

import java.io.Serializable;

/**
 * The cluster aware event to update easy extensions across cluster
 */
public class EasyLogEvent extends AbstractEvent {

    private String eventId;

    private EasyEventTask task;

    private EasyEventStatusType taskStatus;

    private String message;

    private String warning;

    private Throwable exception;

    public EasyLogEvent() {
        super();
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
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

    public EasyEventStatusType getTaskStatus() {
        return taskStatus;
    }

    public void setTaskStatus(EasyEventStatusType taskStatus) {
        this.taskStatus = taskStatus;
    }

    public String getWarning() {
        return warning;
    }

    public void setWarning(String warning) {
        this.warning = warning;
    }
}

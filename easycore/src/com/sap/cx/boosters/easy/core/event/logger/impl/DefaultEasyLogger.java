package com.sap.cx.boosters.easy.core.event.logger.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.event.EventService;

public class DefaultEasyLogger implements EasyLogger {

    private EventService eventService;

    private ClusterService clusterService;

    private Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter;

    private EasyEventService easyEventService;

    /**
     * Creates a base {@link EasyLogEvent} pre-populated with eventId and taskType.
     * All log methods use this to avoid repeating the same setup.
     */
    private EasyLogEvent buildLogEvent(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType) {
        final EasyLogEvent event = new EasyLogEvent();
        event.setEventId(localEvent.getCode());
        event.setTask(taskType);
        return event;
    }

    @Override
    public void logStart(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType) {

        if (null != localEvent) {
            final EasyLogEvent event = buildLogEvent(localEvent, taskType);
            if (clusterService.isClusteringEnabled()) {
                event.setMessage(String.format("Starting to process task '%s' for event '%s' at cluster node '%s'", taskType.getCode(), localEvent.getCode(), clusterService.getClusterId()));
            } else {
                event.setMessage(String.format("Starting to process task '%s' for event '%s'", taskType.getCode(), localEvent.getCode()));
            }
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logMessage(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final String message) {
        if (null != localEvent) {
            final EasyLogEvent event = buildLogEvent(localEvent, taskType);
            event.setMessage(message);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logWarning(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final String message) {
        if (null != localEvent) {
            final EasyLogEvent event = buildLogEvent(localEvent, taskType);
            event.setWarning(message);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logWarning(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final Throwable throwable) {
        if (null != localEvent) {
            final EasyLogEvent event = buildLogEvent(localEvent, taskType);
            event.setTaskStatus(EasyEventStatusType.WARNING);
            event.setException(throwable);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logError(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType, final Throwable throwable) {
        if (null != localEvent) {
            final EasyLogEvent event = buildLogEvent(localEvent, taskType);
            event.setTaskStatus(EasyEventStatusType.FAILED);
            event.setException(throwable);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logEnd(final EasyLocalEventModel localEvent, final EasyExtensionTaskType taskType) {
        if (null != localEvent) {
            final EasyLogEvent event = buildLogEvent(localEvent, taskType);
            event.setTaskStatus(EasyEventStatusType.SUCCESS);
            if (clusterService.isClusteringEnabled()) {
                event.setMessage(String.format("Processed task '%s' for event '%s' at cluster node '%s'", taskType.getCode(), localEvent.getCode(), clusterService.getClusterId()));
            } else {
                event.setMessage(String.format("Processed task '%s' for event '%s'", taskType.getCode(), localEvent.getCode()));
            }
            eventService.publishEvent(event);
        }
    }

    @Override
    public EasyEventLogData getLogsForEvent(final String eventId) {
        return eventLogDataConverter.convert(easyEventService.getEventForCode(eventId));
    }

    @Override
    public EasyEventLogData getLatestEventDetails(final String repositoryCode, final String extensionId) {
        final EasyEventModel event = easyEventService.getLatestEvent(repositoryCode, extensionId);
        if (null == event) {
            return null;
        } else {
            return eventLogDataConverter.convert(event);
        }
    }

    public void setEventService(final EventService eventService) {
        this.eventService = eventService;
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setEventLogDataConverter(final Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter) {
        this.eventLogDataConverter = eventLogDataConverter;
    }


    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}

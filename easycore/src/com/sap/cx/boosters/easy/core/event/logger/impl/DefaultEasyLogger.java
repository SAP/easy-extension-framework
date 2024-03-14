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

    @Override
    public void logStart(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType) {

        if (null != localEvent) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(localEvent.getCode());
            event.setTask(taskType);
            if (clusterService.isClusteringEnabled()) {
                event.setMessage(String.format("Starting to process task '%s' for event '%s' at cluster node '%s'", taskType.getCode(), localEvent.getCode(), clusterService.getClusterId()));
            } else {
                event.setMessage(String.format("Starting to process task '%s' for event '%s'", taskType.getCode(), localEvent.getCode()));
            }
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logMessage(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, String message) {
        if (null != localEvent) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(localEvent.getCode());
            event.setTask(taskType);
            event.setMessage(message);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logWarning(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, String message) {
        if (null != localEvent) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(localEvent.getCode());
            event.setTask(taskType);
            event.setWarning(message);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logWarning(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, Throwable throwable) {
        if (null != localEvent) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(localEvent.getCode());
            event.setTask(taskType);
            event.setTaskStatus(EasyEventStatusType.WARNING);
            event.setException(throwable);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logError(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType, Throwable throwable) {
        if (null != localEvent) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(localEvent.getCode());
            event.setTask(taskType);
            event.setTaskStatus(EasyEventStatusType.FAILED);
            event.setException(throwable);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logEnd(EasyLocalEventModel localEvent, EasyExtensionTaskType taskType) {
        if (null != localEvent) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(localEvent.getCode());
            event.setTask(taskType);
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
    public EasyEventLogData getLogsForEvent(String eventId) {
        return eventLogDataConverter.convert(easyEventService.getEventForCode(eventId));
    }

    @Override
    public EasyEventLogData getLatestEventDetails(String repositoryCode, String extensionId) {
        EasyEventModel event = easyEventService.getLatestEvent(repositoryCode, extensionId);
        if (null == event) {
            return null;
        } else {
            return eventLogDataConverter.convert(event);
        }
    }

    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setEventLogDataConverter(Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter) {
        this.eventLogDataConverter = eventLogDataConverter;
    }


    public void setEasyEventService(EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}

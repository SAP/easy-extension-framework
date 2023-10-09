package com.sap.cx.boosters.easy.core.event.logger.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class DefaultEasyEventLogger implements EasyEventLogger {

    private EventService eventService;

    private ClusterService clusterService;

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    private GenericDao<EasyEventModel> easyEventGenericDao;

    private Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter;

    private EasyExtensionService easyExtensionService;

    private ModelService modelService;

    @Override
    public void logStart(String eventId, EasyEventTask task) {
        if (null != eventId) {
            EasyLocalEventModel localEvent = getLocalEvent(eventId);
            modelService.save(localEvent);
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(eventId);
            event.setTask(task);
            if (clusterService.isClusteringEnabled()) {
                event.setMessage(String.format("Starting to process task '%s' for event '%s' at cluster node '%s'", task, eventId, clusterService.getClusterId()));
            } else {
                event.setMessage(String.format("Starting to process task '%s' for event '%s'", task, eventId));
            }
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logMessage(String eventId, EasyEventTask task, String message) {
        if (null != eventId) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(eventId);
            event.setTask(task);
            event.setMessage(message);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logWarning(String eventId, EasyEventTask task, String message) {
        if (null != eventId) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(eventId);
            event.setTask(task);
            event.setWarning(message);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logError(String eventId, EasyEventTask task, Throwable throwable) {
        if (null != eventId) {
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(eventId);
            event.setTask(task);
            event.setTaskStatus(EasyEventStatusType.FAILED);
            event.setException(throwable);
            eventService.publishEvent(event);
        }
    }

    @Override
    public void logEnd(String eventId, EasyEventTask task) {
        if (null != eventId) {
            EasyLocalEventModel localEvent = getLocalEvent(eventId);
            modelService.save(localEvent);
            EasyLogEvent event = new EasyLogEvent();
            event.setEventId(eventId);
            event.setTask(task);
            if (event.getTaskStatus() != EasyEventStatusType.FAILED) {
                event.setTaskStatus(EasyEventStatusType.SUCCESS);
                if (clusterService.isClusteringEnabled()) {
                    event.setMessage(String.format("Processed task '%s' for event '%s' at cluster node '%s'", task, eventId, clusterService.getClusterId()));
                } else {
                    event.setMessage(String.format("Processed task '%s' for event '%s'", task, eventId));
                }
            }
            eventService.publishEvent(event);
        }
    }

    @Override
    public EasyEventLogData getLogsForEvent(String eventId) {
        return eventLogDataConverter.convert(getEvent(eventId));
    }

    @Override
    public EasyEventLogData getLatestLogs(String repositoryCode, String extensionId) {
        EasyEventModel event = getLatestEvent(repositoryCode, extensionId);
        if (null == event) {
            return null;
        } else {
            return eventLogDataConverter.convert(event);
        }
    }

    @Override
    public EasyEventModel getLatestEvent(String repositoryCode, String extensionId) {
        EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        Collection<EasyEventModel> events = extension.getEvents();
        if (CollectionUtils.isEmpty(events)) {
            return null;
        } else {
            return events.stream().max(Comparator.comparing(EasyEventModel::getStart)).orElse(null);
        }
    }

    @Override
    public int getEventCompletionProgress(EasyEventModel event) {
        if (null != event && CollectionUtils.isNotEmpty(event.getLocalEvents())) {
            return this.getLogsForEvent(event.getCode()).getProgressPercentage();
        }
        return 0;
    }

    private EasyLocalEventModel getLocalEvent(String eventId) {
        List<EasyLocalEventModel> events = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));
        ServicesUtil.validateIfSingleResult(events, String.format("No easy event found with id '%s'.", eventId), String.format("More than one events found with id '%s'.", eventId));
        return events.get(0);
    }

    private EasyEventModel getEvent(String eventId) {
        List<EasyEventModel> events = easyEventGenericDao.find(Map.of(EasyEventModel.CODE, eventId));
        ServicesUtil.validateIfSingleResult(events, String.format("No easy event found with id '%s'.", eventId), String.format("More than one events found with id '%s'.", eventId));
        return events.get(0);
    }

    public void setEventService(EventService eventService) {
        this.eventService = eventService;
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setEasyLocalEventGenericDao(GenericDao<EasyLocalEventModel> easyLocalEventGenericDao) {
        this.easyLocalEventGenericDao = easyLocalEventGenericDao;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyEventGenericDao(GenericDao<EasyEventModel> easyEventGenericDao) {
        this.easyEventGenericDao = easyEventGenericDao;
    }

    public void setEventLogDataConverter(Converter<EasyEventModel, EasyEventLogData> eventLogDataConverter) {
        this.eventLogDataConverter = eventLogDataConverter;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }
}

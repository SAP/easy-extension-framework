/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogDataContainer;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/**
 * The implementation class to listen to the {@link EasyStartupEvent} to reinstall all installed extensions on startup
 */
public class EasyLogEventListener extends AbstractEventListener<EasyLogEvent> {

    /**
     * The Logger constant for {@link EasyLogEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    private ModelService modelService;


    /**
     * listens the {@link EasyLogEvent} and processes the event to perform one of the following tasks:
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyLogEvent event) {
        EasyLocalEventModel localEvent = getLocalEvent(event.getEventId());
        EasyTaskLogDataContainer logsContainer;
        ObjectMapper mapper = new ObjectMapper();
        try {
            if (null == localEvent.getLogs()) {
                logsContainer = new EasyTaskLogDataContainer();
            } else {
                logsContainer = mapper.readValue(localEvent.getLogs(), EasyTaskLogDataContainer.class);
            }

            if (MapUtils.isEmpty(logsContainer.getTaskLogs())) {
                logsContainer.setTaskLogs(new ConcurrentHashMap<>());
            }
            Map<EasyEventTask, EasyTaskLogData> taskLogs = logsContainer.getTaskLogs();
            EasyEventTask taskKey = event.getTask();
            if (!taskLogs.containsKey(taskKey)) {
                EasyTaskLogData taskLogData = new EasyTaskLogData();
                taskLogData.setStatus(EasyEventStatusType.RUNNING.getCode());
                taskLogData.setLogs(new ArrayList<>());
                taskLogs.put(taskKey, taskLogData);
            }

            if (null != event.getMessage()) {
                taskLogs.get(taskKey).getLogs().add(String.format("%s - [INFO] - %s ", DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(new Date()), event.getMessage()));
            }

            if (null != event.getWarning()) {
                taskLogs.get(taskKey).getLogs().add(String.format("%s - [WARN] - %s ", DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(new Date()), event.getWarning()));
            }

            if (null != event.getException()) {
                taskLogs.get(taskKey).setStatus(EasyEventStatusType.FAILED.getCode());
                taskLogs.get(taskKey).getLogs().add(String.format("%s - [ERROR] - %s ", DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(new Date()), ExceptionUtils.getStackTrace(event.getException())));
            }

            if(event.getTaskStatus()==EasyEventStatusType.SUCCESS){
                taskLogs.get(taskKey).setStatus(event.getTaskStatus().getCode());
            }

            localEvent.setLogs(mapper.writeValueAsString(logsContainer));
            modelService.save(localEvent);
        } catch (JsonProcessingException e) {
            LOG.error("JSON parsing failed for easy task logs", e);
        }
    }

    private EasyLocalEventModel getLocalEvent(String eventId) {
        List<EasyLocalEventModel> events = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, eventId));
        ServicesUtil.validateIfSingleResult(events, String.format("No easy event found with id '%s'.", eventId), String.format("More than one events found with id '%s'.", eventId));
        return events.get(0);
    }

    public void setEasyLocalEventGenericDao(GenericDao<EasyLocalEventModel> easyLocalEventGenericDao) {
        this.easyLocalEventGenericDao = easyLocalEventGenericDao;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

}

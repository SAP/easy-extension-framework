/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.EasyStartupEvent;
import com.sap.cx.boosters.easy.core.event.log.EasyEventTaskLog;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.lang.time.DateFormatUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.util.*;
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
        if(localEvent.getStatus()==null){
            localEvent.setStatus(EasyEventStatusType.RUNNING);
        }
        Map<String, List<String>> taskLogs;
        ObjectMapper mapper = new ObjectMapper();
        try {
            if (null == localEvent.getLogs()) {
                taskLogs = new ConcurrentHashMap<>();
            } else {
                taskLogs = mapper.readValue(localEvent.getLogs(), Map.class);
            }

            String taskKey = event.getTask().toString();
            if(!taskLogs.containsKey(taskKey)){
                taskLogs.put(taskKey, new ArrayList<>());
            }

            if (null != event.getMessage()) {
                taskLogs.get(taskKey).add(String.format("%s - [INFO] - %s ", DateFormatUtils.format(event.getTimestamp(), "yyyy-MM-DD HH:mm:ss"), event.getMessage()));
            }
            if (null != event.getException()) {
                localEvent.setStatus(EasyEventStatusType.FAILED);
                taskLogs.get(taskKey).add(String.format("%s - [INFO] - %s ", DateFormatUtils.format(event.getTimestamp(), "yyyy-MM-DD HH:mm:ss"), ExceptionUtils.getStackTrace(event.getException())));
            }

            localEvent.setLogs(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(taskLogs));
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

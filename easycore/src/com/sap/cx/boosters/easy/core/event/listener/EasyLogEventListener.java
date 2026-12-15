/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.listener;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.EasyLogEvent;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.text.ParseException;
import java.util.*;


/**
 * The implementation class to listen to the {@link EasyLogEvent} to reinstall all installed extensions on startup
 */
public class EasyLogEventListener extends AbstractEventListener<EasyLogEvent> {

    /**
     * The Logger constant for {@link EasyLogEventListener}
     */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    private EasyLocalEventService easyLocalEventService;

    private ModelService modelService;


    /**
     * listens the {@link EasyLogEvent} and processes the event to perform one of the following tasks:
     *
     * @param event the event to be processed
     */
    @Override
    protected void onEvent(final EasyLogEvent event) {
        final EasyLocalEventModel localEvent = easyLocalEventService.getEventForCode(event.getEventId());
        final EasyExtensionTaskModel task = getTaskFromEvent(localEvent, event.getTask());
        try {
            if (null == task) {
                this.onEventForLocalEvent(event, localEvent);
            } else {
                this.onEventForTask(task, event);
            }
        } catch (JsonProcessingException | ParseException exception) {
            LOG.error("Parsing failed for easy task logs", exception);
        }
    }

    private void onEventForTask(final EasyExtensionTaskModel task, final EasyLogEvent event) throws JsonProcessingException {

        final List<String> taskLogs;
        final ObjectMapper mapper = new ObjectMapper();

        if (null == task.getLogs()) {
            taskLogs = new LinkedList<>();
        } else {
            taskLogs = mapper.readValue(task.getLogs(), mapper.getTypeFactory().constructParametricType(LinkedList.class, String.class));
        }

        this.updateLogs(event, taskLogs);

        task.setLogs(mapper.writeValueAsString(taskLogs));
        modelService.save(task);
    }

    private void updateLogs(final EasyLogEvent event, final List<String> taskLogs) {
        if (null != event.getMessage()) {
            taskLogs.add(formatInfoMessage(event.getMessage()));
        }

        if (null != event.getWarning()) {
            taskLogs.add(formatWarnMessage(event.getWarning()));
        }

        if (null != event.getException()) {
            if (null != event.getWarning()) {
                taskLogs.add(formatWarnMessage(event.getException()));
            } else if (null != event.getMessage()) {
                taskLogs.add(formatInfoMessage(event.getException()));
            } else {
                taskLogs.add(formatErrorMessage(event.getException()));
            }
        }
    }

    private void onEventForLocalEvent(final EasyLogEvent event, final EasyLocalEventModel localEvent) throws JsonProcessingException, ParseException {

        final String logs = localEvent.getLogs();
        final ObjectMapper mapper = new ObjectMapper();
        final Map<EasyExtensionTaskType, EasyTaskLogData> eventLogs;
        if (null == logs) {
            eventLogs = new LinkedHashMap<>();
        } else {
            eventLogs = mapper.readValue(logs, mapper.getTypeFactory().constructParametricType(LinkedHashMap.class, EasyExtensionTaskType.class, EasyTaskLogData.class));
        }

        final EasyTaskLogData taskLogData = eventLogs.computeIfAbsent(event.getTask(), this::createTaskLogData);
        if (event.getTaskStatus() == EasyEventStatusType.SUCCESS) {
            if (EasyEventStatusType.RUNNING.getCode().equals(taskLogData.getStatus())) {
                taskLogData.setStatus(EasyEventStatusType.SUCCESS.getCode());
            }
            taskLogData.setFinishedAt(DATE_FORMAT.format(new Date()));
            final Date finishedAt = DATE_FORMAT.parse(taskLogData.getFinishedAt());
            final Date startedAt = DATE_FORMAT.parse(taskLogData.getStartedAt());
            taskLogData.setDuration(String.format("%s ms", Math.abs(finishedAt.getTime() - startedAt.getTime())));
        }

        if (!EasyEventStatusType.FAILED.getCode().equals(taskLogData.getStatus()) && null != event.getWarning()) {
            taskLogData.setStatus(EasyEventStatusType.WARNING.getCode());
        }

        if (null == event.getWarning() && null == event.getMessage() && null != event.getException()) {
            taskLogData.setStatus(EasyEventStatusType.FAILED.getCode());
        }

        final List<String> taskLogs = taskLogData.getLogs();
        updateLogs(event, taskLogs);

        localEvent.setLogs(mapper.writeValueAsString(eventLogs));
        modelService.save(localEvent);
    }

    private EasyTaskLogData createTaskLogData(final EasyExtensionTaskType taskType) {
        final EasyTaskLogData taskLogData = new EasyTaskLogData();
        taskLogData.setStartedAt(DATE_FORMAT.format(new Date()));
        taskLogData.setStatus(EasyEventStatusType.RUNNING.getCode());
        taskLogData.setLogs(new LinkedList<>());
        return taskLogData;
    }

    private String formatInfoMessage(final String message) {
        return String.format("%s - [INFO] - %s ", DATE_FORMAT.format(new Date()), message);
    }

    private String formatInfoMessage(final Throwable throwable) {
        return String.format("%s - [INFO] - %s ", DATE_FORMAT.format(new Date()), ExceptionUtils.getStackTrace(throwable));
    }

    private String formatWarnMessage(final String message) {
        return String.format("%s - [WARN] - %s ", DATE_FORMAT.format(new Date()), message);
    }

    private String formatWarnMessage(final Throwable throwable) {
        return String.format("%s - [WARN] - %s ", DATE_FORMAT.format(new Date()), ExceptionUtils.getStackTrace(throwable));
    }

    private String formatErrorMessage(final Throwable throwable) {
        return String.format("%s - [ERROR] - %s ", DATE_FORMAT.format(new Date()), ExceptionUtils.getStackTrace(throwable));
    }

    private EasyExtensionTaskModel getTaskFromEvent(final EasyLocalEventModel event, final EasyExtensionTaskType type) {
        if (CollectionUtils.isEmpty(event.getTasks())) {
            return null;
        } else {
            return event.getTasks().stream().filter(task -> task.getType() == type).findFirst().orElse(null);
        }
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyLocalEventService(final EasyLocalEventService easyLocalEventService) {
        this.easyLocalEventService = easyLocalEventService;
    }
}

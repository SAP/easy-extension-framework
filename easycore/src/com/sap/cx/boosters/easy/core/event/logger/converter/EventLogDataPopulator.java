package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class EventLogDataPopulator implements Populator<EasyEventModel, EasyEventLogData> {

    private static final Logger LOG = LoggerFactory.getLogger(EventLogDataPopulator.class);

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    @Override
    public void populate(EasyEventModel source, EasyEventLogData target) throws ConversionException {
        target.setEventId(source.getCode());
        target.setType(source.getType().getCode());
        target.setMasterNodeId(source.getMasterNodeId());
        target.setMasterNodeType(source.getMasterNodeType());
        populateVersionAndRevision(source, target);
        if (null != source.getExtension()) {
            target.setExtensionId(source.getExtension().getId());
        }
        if (null != source.getRepository()) {
            target.setRepository(source.getRepository().getCode());
        }
        target.setUserId(source.getUser().getUid());
        target.setStatus(source.getStatus().getCode());
        target.setStartedAt(DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(source.getStart()));
        if (null != source.getEnd()) {
            target.setFinishedAt(DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(source.getEnd()));
        }
        populateClusterEventLogData(source, target);
        populateCompletionProgress(source, target);
    }

    private void populateCompletionProgress(EasyEventModel event, EasyEventLogData target) {
        if (event.getStatus() == EasyEventStatusType.SUCCESS) {
            target.setProgressPercentage(100);
        } else {
            Map<String, List<EasyLocalEventLogData>> clusterLogData = target.getClusterLogData();
            if (MapUtils.isEmpty(clusterLogData)) {
                target.setProgressPercentage(0);
            } else {
                int completionValuePerLocalEvent = 100;
                int clusterSize = event.getClusterSizeOnEventCreation();
                int totalPossibleCompletionValue = completionValuePerLocalEvent * clusterSize;
                List<EasyLocalEventLogData> localEventLogs = new ArrayList<>();
                clusterLogData.forEach((key, value) -> localEventLogs.addAll(value));
                AtomicInteger completionValueForLocalEvents = new AtomicInteger(0);
                localEventLogs.forEach(localEventLog -> completionValueForLocalEvents.getAndAdd(getProgressForLocalEvent(localEventLog)));
                target.setProgressPercentage(100 * completionValueForLocalEvents.get() / totalPossibleCompletionValue);
            }
        }
    }

    private int getProgressForLocalEvent(EasyLocalEventLogData localEventLog) {
        EasyLocalEventModel localEvent = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, localEventLog.getLocalEventId())).get(0);
        if (MapUtils.isEmpty(localEventLog.getLogs())) {
            return 0;
        }
        int completedTasksCount = localEventLog.getLogs().entrySet().stream().filter(entry -> !StringUtils.equalsIgnoreCase(entry.getValue().getStatus(), EasyEventStatusType.RUNNING.getCode())).toList().size();
        if(CollectionUtils.isEmpty(localEvent.getApplicableTasks())){
            return 0;
        }
        return completedTasksCount * 100 / localEvent.getApplicableTasks().size();
    }

    private void populateVersionAndRevision(EasyEventModel source, EasyEventLogData target) {
        target.setRepositoryRevision(source.getRepositoryRevision());
        target.setExtensionVersion(source.getExtensionVersion());
    }

    private void populateClusterEventLogData(EasyEventModel source, EasyEventLogData target) {
        Collection<EasyLocalEventModel> localEvents = source.getLocalEvents();
        if (!CollectionUtils.isEmpty(localEvents)) {
            Map<String, List<EasyLocalEventLogData>> localEventLogs = target.getClusterLogData();
            if (CollectionUtils.isEmpty(localEventLogs)) {
                localEventLogs = new LinkedHashMap<>();
                target.setClusterLogData(localEventLogs);
            }

            for (EasyLocalEventModel event : localEvents.stream().sorted(Comparator.comparing(EasyLocalEventModel::getStart)).toList()) {
                List<EasyLocalEventLogData> logs;
                if (localEventLogs.containsKey(event.getNodeType())) {
                    logs = localEventLogs.get(event.getNodeType());
                } else {
                    logs = new ArrayList<>();
                }
                populateLogEvent(event, logs);
                localEventLogs.put(event.getNodeType(), logs);
            }
        }
    }

    private void populateLogEvent(EasyLocalEventModel event, List<EasyLocalEventLogData> logs) {
        EasyLocalEventLogData data = new EasyLocalEventLogData();
        data.setLocalEventId(event.getCode());
        data.setNodeId(event.getNodeId());
        data.setNodeType(event.getNodeType());
        data.setNodeName(String.format("%s-%s", event.getNodeType(), event.getNodeId()));
        data.setStartedAt(DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(event.getStart()));
        if (null != event.getEnd()) {
            data.setFinishedAt(DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(event.getEnd()));
        }
        data.setStatus(event.getStatus().getCode());
        if (StringUtils.isNotEmpty(event.getLogs())) {
            ObjectMapper mapper = new ObjectMapper();
            try {
                data.setLogs(mapper.readValue(event.getLogs(), mapper.getTypeFactory().constructParametricType(LinkedHashMap.class, EasyEventTask.class, EasyTaskLogData.class)));
            } catch (JsonProcessingException e) {
                LOG.error("Failed to parse JSON", e);
            }
        }
        logs.add(data);
    }

    public void setEasyLocalEventGenericDao(GenericDao<EasyLocalEventModel> easyLocalEventGenericDao) {
        this.easyLocalEventGenericDao = easyLocalEventGenericDao;
    }
}

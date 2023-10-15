package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.FastDateFormat;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class EventLogDataPopulator implements Populator<EasyEventModel, EasyEventLogData> {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    private GenericDao<EasyLocalEventModel> easyLocalEventGenericDao;

    private Converter<EasyExtensionTaskModel, EasyTaskLogData> easyExtensionTaskLogDataConverter;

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
        target.setStartedAt(DATE_FORMAT.format(source.getStart()));
        if (null != source.getEnd()) {
            target.setFinishedAt(DATE_FORMAT.format(source.getEnd()));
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
                target.setProgressPercentage(Math.min(100 * completionValueForLocalEvents.get() / totalPossibleCompletionValue, 100));
            }
        }
    }

    private int getProgressForLocalEvent(EasyLocalEventLogData localEventLog) {
        EasyLocalEventModel localEvent = easyLocalEventGenericDao.find(Map.of(EasyLocalEventModel.CODE, localEventLog.getLocalEventId())).get(0);
        if (MapUtils.isEmpty(localEventLog.getLogs())) {
            return 0;
        }
        int completedTasksCount = localEventLog.getLogs().entrySet().stream().filter(entry -> !StringUtils.equalsIgnoreCase(entry.getValue().getStatus(), EasyEventStatusType.RUNNING.getCode())).toList().size();
        if (CollectionUtils.isEmpty(localEvent.getApplicableTasks())) {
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
            if (MapUtils.isEmpty(localEventLogs)) {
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
        data.setStartedAt(DATE_FORMAT.format(event.getStart()));
        if (null != event.getEnd()) {
            data.setFinishedAt(DATE_FORMAT.format(event.getEnd()));
        }
        data.setStatus(event.getStatus().getCode());
        if (MapUtils.isEmpty(data.getLogs())) {
            data.setLogs(new LinkedHashMap<>());
        }
        if (StringUtils.isNotEmpty(event.getLogs())) {
            ObjectMapper mapper = new ObjectMapper();
            try {
                data.setLogs(mapper.readValue(event.getLogs(), mapper.getTypeFactory().constructParametricType(LinkedHashMap.class, EasyExtensionTaskType.class, EasyTaskLogData.class)));
            } catch (JsonProcessingException exception) {
                throw new ConversionException("Failed to process logs json.", exception);
            }
        }
        if (CollectionUtils.isNotEmpty(event.getTasks())) {
            event.getTasks().forEach(task -> populateTaskLogs(task, data.getLogs()));
        }
        logs.add(data);
    }

    private void populateTaskLogs(EasyExtensionTaskModel task, Map<EasyExtensionTaskType, EasyTaskLogData> logs) {
        logs.put(task.getType(), easyExtensionTaskLogDataConverter.convert(task));
    }

    public void setEasyLocalEventGenericDao(GenericDao<EasyLocalEventModel> easyLocalEventGenericDao) {
        this.easyLocalEventGenericDao = easyLocalEventGenericDao;
    }

    public void setEasyExtensionTaskLogDataConverter(Converter<EasyExtensionTaskModel, EasyTaskLogData> easyExtensionTaskLogDataConverter) {
        this.easyExtensionTaskLogDataConverter = easyExtensionTaskLogDataConverter;
    }
}

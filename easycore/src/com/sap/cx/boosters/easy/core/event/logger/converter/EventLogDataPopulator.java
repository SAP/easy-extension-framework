package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyExtensionEventData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.FastDateFormat;

import java.util.*;

public class EventLogDataPopulator implements Populator<EasyEventModel, EasyEventLogData> {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    private Converter<EasyExtensionTaskModel, EasyTaskLogData> easyExtensionTaskLogDataConverter;

    private EasyEventService easyEventService;

    @Override
    public void populate(final EasyEventModel source, final EasyEventLogData target) throws ConversionException {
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
        populateExtensionEvents(source, target);
        target.setProgressPercentage(easyEventService.getCompletionProgress(source));
    }

    private void populateExtensionEvents(final EasyEventModel source, final EasyEventLogData target) {
        if (EasyRepositoryOperations.isRepositoryOperation(source.getType())) {
            target.setExtensionEvents(CollectionUtils.emptyIfNull(source.getExtensionEvents()).stream()
                    .sorted(Comparator.comparing(EasyEventModel::getStart)).map(this::toExtensionEventData).toList());
        }
    }

    private EasyExtensionEventData toExtensionEventData(final EasyEventModel event) {
        final EasyExtensionEventData data = new EasyExtensionEventData();
        data.setEventId(event.getCode());
        data.setType(event.getType().getCode());
        data.setStatus(event.getStatus().getCode());
        if (null != event.getExtension()) {
            data.setExtensionId(event.getExtension().getId());
        }
        return data;
    }

    private void populateVersionAndRevision(final EasyEventModel source, final EasyEventLogData target) {
        target.setRepositoryRevision(source.getRepositoryRevision());
        target.setExtensionVersion(source.getExtensionVersion());
    }

    private void populateClusterEventLogData(final EasyEventModel source, final EasyEventLogData target) {
        final Collection<EasyLocalEventModel> localEvents = source.getLocalEvents();
        if (!CollectionUtils.isEmpty(localEvents)) {
            Map<String, List<EasyLocalEventLogData>> localEventLogs = target.getClusterLogData();
            if (MapUtils.isEmpty(localEventLogs)) {
                localEventLogs = new LinkedHashMap<>();
                target.setClusterLogData(localEventLogs);
            }

            for (final EasyLocalEventModel event : localEvents.stream().sorted(Comparator.comparing(EasyLocalEventModel::getStart)).toList()) {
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

    private void populateLogEvent(final EasyLocalEventModel event, final List<EasyLocalEventLogData> logs) {
        final EasyLocalEventLogData data = new EasyLocalEventLogData();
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
            final ObjectMapper mapper = new ObjectMapper();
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

    private void populateTaskLogs(final EasyExtensionTaskModel task, final Map<EasyExtensionTaskType, EasyTaskLogData> logs) {
        logs.put(task.getType(), easyExtensionTaskLogDataConverter.convert(task));
    }

    public void setEasyExtensionTaskLogDataConverter(final Converter<EasyExtensionTaskModel, EasyTaskLogData> easyExtensionTaskLogDataConverter) {
        this.easyExtensionTaskLogDataConverter = easyExtensionTaskLogDataConverter;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }
}

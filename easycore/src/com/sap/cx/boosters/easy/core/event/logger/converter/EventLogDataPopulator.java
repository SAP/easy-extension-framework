package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;

import java.util.*;

public class EventLogDataPopulator implements Populator<EasyEventModel, EasyEventLogData> {

    private static final Logger LOG = LoggerFactory.getLogger(EventLogDataPopulator.class);

    @Override
    public void populate(EasyEventModel source, EasyEventLogData target) throws ConversionException {
        target.setEventId(source.getCode());
        target.setType(source.getType().getCode());
        target.setMasterNodeId(source.getMasterNodeId());
        target.setMasterNodeType(source.getMasterNodeType());
        populateVersionAndRevision(source, target);
        if(null!=source.getExtension()) {
            target.setExtensionId(source.getExtension().getId());
        }
        if(null!=source.getRepository()) {
            target.setRepository(source.getRepository().getCode());
        }
        target.setUserId(source.getUser().getUid());
        target.setStatus(source.getStatus().getCode());
        target.setStartedAt(DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(source.getStart()));
        if (null != source.getEnd()) {
            target.setFinishedAt(DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.format(source.getEnd()));
        }
        populateClusterEventLogData(source, target);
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
                if(localEventLogs.containsKey(event.getNodeType())){
                    logs = localEventLogs.get(event.getNodeType());
                }else{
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
        data.setNodeName(String.format("%s-%s",event.getNodeType(), event.getNodeId()));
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

}

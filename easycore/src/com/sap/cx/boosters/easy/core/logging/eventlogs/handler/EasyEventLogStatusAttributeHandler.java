/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.logging.eventlogs.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.StdDateFormat;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatus;
import com.sap.cx.boosters.easy.core.model.EasyEventLogModel;
import com.sap.cx.boosters.easycore.data.EasyEventData;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * The type Easy event log status attribute handler.
 */
public class EasyEventLogStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatus, EasyEventLogModel> {
    private static final Logger LOG = LoggerFactory.getLogger(EasyEventLogStatusAttributeHandler.class);

    @Override
    public EasyEventStatus get(EasyEventLogModel model) {
        String eventData = model.getEventData();
        var status = EasyEventStatus.UNKNOWN;
        if (StringUtils.isNotEmpty(eventData)) {
            var mapper = new ObjectMapper();
            mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            mapper.setDateFormat(new StdDateFormat().withColonInTimeZone(true));
            try {
                List<EasyEventData> easyEvents = mapper.readValue(eventData, mapper.getTypeFactory().constructCollectionType(List.class, EasyEventData.class));
                if (CollectionUtils.isNotEmpty(easyEvents)) {
                    status = getStatus(easyEvents);
                }
            } catch (JsonProcessingException e) {
                LOG.error("Error occurred while parsing easy events.", e);
            }
        }
        return status;
    }

    private EasyEventStatus getStatus(List<EasyEventData> easyEvents) {
        EasyEventStatus status = EasyEventStatus.UNKNOWN;
        if (easyEvents.size() == 1 && null == easyEvents.get(0).getExtensionName()) {
            status = EasyEventStatus.IN_PROGRESS;
        } else {
            if (easyEvents.stream().allMatch(event -> "SUCCESS".equals(event.getStatus()))) {
                status = EasyEventStatus.COMPLETED;
            }
            if (easyEvents.stream().anyMatch(event -> "STARTED".equals(event.getStatus()))) {
                status = EasyEventStatus.IN_PROGRESS;
            }
            if (easyEvents.stream().anyMatch(event -> "ERROR".equals(event.getStatus()))) {
                status = EasyEventStatus.ERROR;
            }
        }
        return status;
    }

    @Override
    public void set(EasyEventLogModel model, EasyEventStatus easyEventType) {
        throw new UnsupportedOperationException("Status is not writable ...");
    }
}

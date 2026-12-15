package com.sap.cx.boosters.easy.core.attribute.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.ParseException;
import java.util.*;

public class EasyLocalEventEndTimeAttributeHandler implements DynamicAttributeHandler<Date, EasyLocalEventModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyLocalEventEndTimeAttributeHandler.class);

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @Override
    public Date get(final EasyLocalEventModel model) {
        final Collection<EasyExtensionTaskModel> tasks = model.getTasks();
        if (null != model.getStatus() && model.getStatus() != EasyEventStatusType.RUNNING) {
            if (model.getGlobalEvent().getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
                return this.getForRepositoryEvent(model);
            } else {
                return tasks.stream().map(EasyExtensionTaskModel::getEndTime).filter(Objects::nonNull).max(Date::compareTo).orElse(this.getForRepositoryEvent(model));
            }
        }
        return null;
    }

    private Date getForRepositoryEvent(final EasyLocalEventModel event) {
        final String logs = event.getLogs();
        if (null != logs) {
            try {
                final ObjectMapper mapper = new ObjectMapper();
                final Map<EasyExtensionTaskType, EasyTaskLogData> eventLogs = mapper.readValue(logs, mapper.getTypeFactory().constructParametricType(LinkedHashMap.class, EasyExtensionTaskType.class, EasyTaskLogData.class));
                if (MapUtils.isNotEmpty(eventLogs)) {
                    return eventLogs.values().stream().map(EasyTaskLogData::getFinishedAt).filter(Objects::nonNull).map(this::parseDate).filter(Objects::nonNull).max(Date::compareTo).orElse(null);
                }
            } catch (JsonProcessingException exception) {
                LOG.error("Failed to process logs.", exception);
            }
        }
        return null;
    }

    private Date parseDate(final String dateString) {
        try {
            return DATE_FORMAT.parse(dateString);
        } catch (ParseException exception) {
            return null;
        }
    }

    @Override
    public void set(final EasyLocalEventModel model, final Date endTime) {
        throw new UnsupportedOperationException("End time is a read only attribute");
    }
}

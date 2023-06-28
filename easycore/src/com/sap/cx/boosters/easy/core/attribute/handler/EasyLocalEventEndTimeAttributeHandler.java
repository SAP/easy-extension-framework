package com.sap.cx.boosters.easy.core.attribute.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.FastDateFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.ParseException;
import java.util.*;

public class EasyLocalEventEndTimeAttributeHandler implements DynamicAttributeHandler<Date, EasyLocalEventModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyLocalEventEndTimeAttributeHandler.class);

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    @Override
    public Date get(EasyLocalEventModel model) {
        String logs = model.getLogs();
        if (StringUtils.isNotEmpty(logs)) {
            ObjectMapper mapper = new ObjectMapper();
            try {
                Map<EasyEventTask, EasyTaskLogData> taskLogs = mapper.readValue(logs, mapper.getTypeFactory().constructParametricType(Map.class, EasyEventTask.class, EasyTaskLogData.class));
                List<Date> taskFinishDates = new ArrayList<>();
                if (MapUtils.isNotEmpty(taskLogs)) {
                    for (Map.Entry<EasyEventTask, EasyTaskLogData> entry : taskLogs.entrySet()) {
                        Date taskFinishDate = getEndDateFromTaskLogData(entry.getValue());
                        if (taskFinishDate == null) {
                            return null;
                        } else {
                            taskFinishDates.add(taskFinishDate);
                        }
                    }
                }
                if (!taskFinishDates.isEmpty()) {
                    Collections.sort(taskFinishDates);
                    return taskFinishDates.get(taskFinishDates.size() - 1);
                }
            } catch (JsonProcessingException | ParseException e) {
                LOG.error("Failed to process the EasyLocalEventEndTimeAttributeHandler to get 'endTime' for the local event '{}' ", model.getCode(), e);
            }
        }
        return null;
    }

    private Date getEndDateFromTaskLogData(EasyTaskLogData taskLogData) throws ParseException{
        if(taskLogData == null || taskLogData.getFinishedAt() == null){
            return null;
        }
        return DATE_FORMAT.parse(taskLogData.getFinishedAt());
    }

    @Override
    public void set(EasyLocalEventModel model, Date endTime) {
        throw new UnsupportedOperationException("End time is a read only attribute");
    }
}

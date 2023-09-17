package com.sap.cx.boosters.easy.core.attribute.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.commons.lang3.time.FastDateFormat;

import java.text.ParseException;
import java.util.Date;
import java.util.Map;

public class EasyLocalEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyLocalEventModel> {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    private ConfigurationService configurationService;

    @Override
    public EasyEventStatusType get(EasyLocalEventModel model) {
        String logs = model.getLogs();
        if (StringUtils.isNotEmpty(logs)) {
            ObjectMapper mapper = new ObjectMapper();
            try {
                Map<EasyEventTask, EasyTaskLogData> taskLogs = mapper.readValue(logs, mapper.getTypeFactory().constructParametricType(Map.class, EasyEventTask.class, EasyTaskLogData.class));

                if (MapUtils.isNotEmpty(taskLogs) && taskLogs.entrySet().stream().anyMatch(taskLog -> null == taskLog.getValue() || EasyEventStatusType.RUNNING.getCode().equals(taskLog.getValue().getStatus()))) {
                    if (taskLogs.entrySet().stream().anyMatch(taskLog -> this.isTimedOut(taskLog.getValue()))) {
                        return EasyEventStatusType.FAILED;
                    }
                    return EasyEventStatusType.RUNNING;
                }

                if (MapUtils.isNotEmpty(taskLogs) && taskLogs.entrySet().stream().anyMatch(taskLog -> EasyEventStatusType.FAILED.getCode().equals(taskLog.getValue().getStatus()))) {
                    return EasyEventStatusType.FAILED;
                }

            } catch (JsonProcessingException e) {
                return EasyEventStatusType.FAILED;
            }
        } else {
            return EasyEventStatusType.RUNNING;
        }
        return EasyEventStatusType.SUCCESS;
    }

    private boolean isTimedOut(EasyTaskLogData taskLogData) {
        try {
            long duration = new Date().getTime()
                    - DateUtils.parseDate(taskLogData.getStartedAt(), DATE_FORMAT.getPattern(),
                    DateFormatUtils.ISO_8601_EXTENDED_DATETIME_TIME_ZONE_FORMAT.getPattern()).getTime();
            return duration > configurationService.getConfiguration().getLong("easy.extension.task.timeout", 900) * 1000;
        } catch (ParseException e) {
            return true;
        }
    }

    @Override
    public void set(EasyLocalEventModel model, EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}

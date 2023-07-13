package com.sap.cx.boosters.easy.core.attribute.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Map;

public class EasyLocalEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyLocalEventModel> {
    @Override
    public EasyEventStatusType get(EasyLocalEventModel model) {
        String logs = model.getLogs();
        if (StringUtils.isNotEmpty(logs)) {
            ObjectMapper mapper = new ObjectMapper();
            try {
                Map<EasyEventTask, EasyTaskLogData> taskLogs = mapper.readValue(logs, mapper.getTypeFactory().constructParametricType(Map.class, EasyEventTask.class, EasyTaskLogData.class));
                if (MapUtils.isNotEmpty(taskLogs) && taskLogs.entrySet().stream().anyMatch(taskLog -> null == taskLog.getValue() || EasyEventStatusType.RUNNING.getCode().equals(taskLog.getValue().getStatus()))) {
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

    @Override
    public void set(EasyLocalEventModel model, EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }
}

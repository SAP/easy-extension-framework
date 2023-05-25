package com.sap.cx.boosters.easy.core.attribute.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogDataContainer;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.util.Collection;

public class EasyLocalEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyLocalEventModel> {
    @Override
    public EasyEventStatusType get(EasyLocalEventModel model) {
        String logs = model.getLogs();
        if(StringUtils.isNotEmpty(logs)) {
            ObjectMapper mapper = new ObjectMapper();
            try {
                EasyTaskLogDataContainer container = mapper.readValue(logs, EasyTaskLogDataContainer.class);
                if(null==model.getEnd()){
                    return EasyEventStatusType.RUNNING;
                }

                if(MapUtils.isNotEmpty(container.getTaskLogs()) && container.getTaskLogs().entrySet().stream().anyMatch(taskLog -> EasyEventStatusType.FAILED.getCode().equals(taskLog.getValue().getStatus()))){
                    return EasyEventStatusType.FAILED;
                }
            } catch (JsonProcessingException e) {
                return EasyEventStatusType.FAILED;
            }
        }
        return EasyEventStatusType.SUCCESS;
    }

    @Override
    public void set(EasyLocalEventModel model, EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }
}

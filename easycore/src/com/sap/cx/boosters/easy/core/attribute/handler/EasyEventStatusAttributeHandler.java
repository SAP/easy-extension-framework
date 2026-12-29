package com.sap.cx.boosters.easy.core.attribute.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class EasyEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyEventModel> {

    @Override
    public EasyEventStatusType get(final EasyEventModel model) {
        final Collection<EasyLocalEventModel> localEvents = model.getLocalEvents();
        if (CollectionUtils.isEmpty(localEvents)) {
            return EasyEventStatusType.RUNNING;
        }

        if (localEvents.stream().anyMatch(localEvent -> localEvent.getStatus() == EasyEventStatusType.RUNNING)) {
            return EasyEventStatusType.RUNNING;
        }
        if (localEvents.stream().anyMatch(localEvent -> localEvent.getStatus() == EasyEventStatusType.FAILED)) {
            return EasyEventStatusType.FAILED;
        }

        if (localEvents.stream().anyMatch(localEvent -> localEvent.getStatus() == EasyEventStatusType.WARNING)) {
            return EasyEventStatusType.WARNING;
        }

        if(localEvents.stream().anyMatch(this::isValidationFailure)){
            return EasyEventStatusType.FAILED;
        }

        // More local events than expected are fine: soon after a start, a node may not know all other nodes yet
        if (this.shouldCheckForCluster(model) && null != model.getClusterSizeOnEventCreation() && localEvents.size() < model.getClusterSizeOnEventCreation()) {
            return EasyEventStatusType.RUNNING;
        }
        return EasyEventStatusType.SUCCESS;
    }

    private boolean isValidationFailure(final EasyLocalEventModel localEvent){
        final var logs = localEvent.getLogs();
        if(StringUtils.isNotEmpty(logs)){
            final var mapper = new ObjectMapper();
            try {
                final Map<EasyExtensionTaskType, EasyTaskLogData>  eventLogs = mapper.readValue(logs, mapper.getTypeFactory().constructParametricType(LinkedHashMap.class, EasyExtensionTaskType.class, EasyTaskLogData.class));
                if(eventLogs.containsKey(EasyExtensionTaskType.VALIDATION)){
                    return EasyEventStatusType.FAILED.getCode().equals(eventLogs.get(EasyExtensionTaskType.VALIDATION).getStatus());
                }
            } catch (JsonProcessingException exception) {
                return true;
            }
        }
        return false;
    }

    private boolean shouldCheckForCluster(final EasyEventModel event) {
        if (event.getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
            return false;
        } else {
            return !BooleanUtils.isTrue(event.getStartup());
        }
    }

    @Override
    public void set(final EasyEventModel model, final EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }

}

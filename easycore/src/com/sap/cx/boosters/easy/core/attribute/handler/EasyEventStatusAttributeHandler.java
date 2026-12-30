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

import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class EasyEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyEventModel> {

    private long nodeStartTimeoutSeconds;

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
        if (!BooleanUtils.isTrue(model.getStartup()) && null != model.getClusterSizeOnEventCreation() && localEvents.size() < model.getClusterSizeOnEventCreation()) {
            return this.isNodeMissing(model) ? EasyEventStatusType.WARNING : EasyEventStatusType.RUNNING;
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

    /**
     * A running update locks the whole repository, so it can't wait forever for a node that has stopped.
     */
    private boolean isNodeMissing(final EasyEventModel event) {
        if (event.getType() != EasyEventTypeEnum.UPDATE_REPOSITORY) {
            return false;
        }
        final Instant lastEnd = event.getLocalEvents().stream().map(EasyLocalEventModel::getEnd).filter(Objects::nonNull)
                .max(Date::compareTo).orElse(event.getStart()).toInstant();
        return lastEnd.plusSeconds(nodeStartTimeoutSeconds).isBefore(Instant.now());
    }

    public void setNodeStartTimeoutSeconds(final long nodeStartTimeoutSeconds) {
        this.nodeStartTimeoutSeconds = nodeStartTimeoutSeconds;
    }

    @Override
    public void set(final EasyEventModel model, final EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }

}

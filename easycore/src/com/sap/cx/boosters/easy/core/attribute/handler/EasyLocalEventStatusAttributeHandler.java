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
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class EasyLocalEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyLocalEventModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyLocalEventStatusAttributeHandler.class);

    @Override
    public EasyEventStatusType get(final EasyLocalEventModel event) {
        if (event.getGlobalEvent().getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
            return this.getEventStatusForRepositoryEvent(event);
        } else {
            final EasyEventStatusType status = this.getEventStatusForExtensionEvent(event);
            if (status == EasyEventStatusType.RUNNING && null != event.getLogs()) {
                return this.getEventStatusForRepositoryEvent(event);
            }
            return status;
        }
    }


    private EasyEventStatusType getEventStatusForRepositoryEvent(final EasyLocalEventModel event) {
        final String logs = event.getLogs();
        if (null != logs) {
            try {
                final ObjectMapper mapper = new ObjectMapper();
                final Map<EasyExtensionTaskType, EasyTaskLogData> eventLogs = mapper.readValue(logs, mapper.getTypeFactory()
                        .constructParametricType(LinkedHashMap.class, EasyExtensionTaskType.class, EasyTaskLogData.class));
                if (MapUtils.isNotEmpty(eventLogs)) {
                    final List<EasyEventStatusType> statuses = eventLogs.values().stream().filter(Objects::nonNull)
                            .map(EasyTaskLogData::getStatus).map(EasyEventStatusType::valueOf).toList();
                    return getConsolidatedStatus(statuses);
                }
            } catch (JsonProcessingException exception) {
                LOG.error("Failed to process logs.", exception);
                return EasyEventStatusType.FAILED;
            }
        }
        return EasyEventStatusType.RUNNING;
    }

    private EasyEventStatusType getConsolidatedStatus(final List<EasyEventStatusType> statuses) {
        if (statuses.stream().anyMatch(status -> status == EasyEventStatusType.RUNNING)) {
            return EasyEventStatusType.RUNNING;
        }
        if (statuses.stream().anyMatch(status -> status == EasyEventStatusType.FAILED)) {
            return EasyEventStatusType.FAILED;
        }
        if (statuses.stream().anyMatch(status -> status == EasyEventStatusType.WARNING)) {
            return EasyEventStatusType.WARNING;
        }

        if (statuses.stream().allMatch(status -> status == EasyEventStatusType.SUCCESS)) {
            return EasyEventStatusType.SUCCESS;
        }
        return EasyEventStatusType.RUNNING;
    }

    private EasyEventStatusType getEventStatusForExtensionEvent(final EasyLocalEventModel event) {
        final Collection<EasyExtensionTaskModel> tasks = event.getTasks();
        if (CollectionUtils.isNotEmpty(tasks)) {
            return getConsolidatedStatus(tasks.stream().map(EasyExtensionTaskModel::getStatus).toList());
        } else {
            return EasyEventStatusType.RUNNING;
        }
    }

    @Override
    public void set(final EasyLocalEventModel model, final EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }

}

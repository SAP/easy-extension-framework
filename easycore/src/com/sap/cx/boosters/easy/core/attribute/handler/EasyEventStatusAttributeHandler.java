package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang.BooleanUtils;

import java.util.Collection;

public class EasyEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyEventModel> {

    @Override
    public EasyEventStatusType get(EasyEventModel model) {
        Collection<EasyLocalEventModel> localEvents = model.getLocalEvents();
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

        if (this.shouldCheckForCluster(model) && null != model.getClusterSizeOnEventCreation() && model.getClusterSizeOnEventCreation() != localEvents.size()) {
            return EasyEventStatusType.RUNNING;
        }
        return EasyEventStatusType.SUCCESS;
    }

    private boolean shouldCheckForCluster(EasyEventModel event) {
        if (event.getType() == EasyEventTypeEnum.UPDATE_REPOSITORY) {
            return false;
        } else {
            return !BooleanUtils.isTrue(event.getStartup());
        }
    }

    @Override
    public void set(EasyEventModel model, EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }

}

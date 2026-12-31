package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collection;
import java.util.Date;
import java.util.Objects;

public class EasyEventEndTimeAttributeHandler implements DynamicAttributeHandler<Date, EasyEventModel> {
    @Override
    public Date get(final EasyEventModel model) {
        final Collection<EasyLocalEventModel> localEvents = model.getLocalEvents();
        if (null != model.getStatus() && model.getStatus() != EasyEventStatusType.RUNNING && CollectionUtils.isNotEmpty(localEvents)) {
            return localEvents.stream().map(EasyLocalEventModel::getEnd).filter(Objects::nonNull).max(Date::compareTo).orElse(null);
        }
        return null;
    }

    @Override
    public void set(final EasyEventModel model, final Date endTime) {
        throw new UnsupportedOperationException("End time is a read only attribute");
    }
}

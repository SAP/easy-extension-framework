package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

import java.util.Date;

public class EasyEventEndTimeAttributeHandler implements DynamicAttributeHandler<Date, EasyEventModel> {
    @Override
    public Date get(EasyEventModel model) {
        return null;
    }

    @Override
    public void set(EasyEventModel model, Date endTime) {

    }
}

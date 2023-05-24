package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

public class EasyLocalEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyEventModel> {
    @Override
    public EasyEventStatusType get(EasyEventModel model) {
        return null;
    }

    @Override
    public void set(EasyEventModel model, EasyEventStatusType easyEventStatusType) {

    }
}

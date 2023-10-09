package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.event.validation.EasyEventValidator;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;

import javax.validation.ValidationException;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public abstract class AbstractEasyEventValidator implements EasyEventValidator {

    protected EasyConfigurationHelper easyConfigurationHelper;

    @Override
    public void validate(EasyEventModel easyEvent) {
        validateParameterNotNull(easyEvent, "easy event can not be null");
        if(easyConfigurationHelper.easyEnabled()){
            this.validateEvent(easyEvent);
        }else {
            throw new ValidationException("Easy is not enabled.");
        }
    }

    protected abstract void validateEvent(EasyEventModel easyEvent);

    public void setEasyConfigurationHelper(EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }
}

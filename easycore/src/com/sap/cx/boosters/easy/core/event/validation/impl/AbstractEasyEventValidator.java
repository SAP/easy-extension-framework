package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.event.validation.EasyEventValidator;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;

import jakarta.validation.ValidationException;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNull;

public abstract class AbstractEasyEventValidator implements EasyEventValidator {

    protected EasyCoreHelper easyCoreHelper;

    @Override
    public void validate(final EasyEventModel easyEvent) {
        validateParameterNotNull(easyEvent, "easy event can not be null");
        if (easyCoreHelper.easyEnabled()) {
            this.validateEvent(easyEvent);
        } else {
            throw new ValidationException("Easy is not enabled.");
        }
    }

    protected abstract void validateEvent(final EasyEventModel easyEvent);

    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}

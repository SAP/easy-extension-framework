package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.interceptor.InterceptorException;

public class EasyRepositoryValidationFailedInterceptorException extends InterceptorException {
    public EasyRepositoryValidationFailedInterceptorException(String message) {
        super(message);
    }
}

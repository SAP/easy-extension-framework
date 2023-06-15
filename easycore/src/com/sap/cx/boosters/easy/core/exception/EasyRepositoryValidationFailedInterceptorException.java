/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.interceptor.InterceptorException;

/**
 * The type Easy repository validation failed interceptor exception.
 */
public class EasyRepositoryValidationFailedInterceptorException extends InterceptorException {
    /**
     * Instantiates a new Easy repository validation failed interceptor exception.
     *
     * @param message the message
     */
    public EasyRepositoryValidationFailedInterceptorException(String message) {
        super(message);
    }
}

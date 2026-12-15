/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.interceptor.InterceptorException;

/**
 * The type Easy repository unable to connect interceptor exception.
 */
public class EasyRepositoryUnableToConnectInterceptorException extends InterceptorException {
    /**
     * Instantiates a new Easy repository unable to connect interceptor exception.
     *
     * @param message the message
     */
    public EasyRepositoryUnableToConnectInterceptorException(String message) {
        super(message);
    }
}

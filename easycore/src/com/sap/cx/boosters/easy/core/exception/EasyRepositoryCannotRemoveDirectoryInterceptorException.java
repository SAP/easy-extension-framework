/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.interceptor.InterceptorException;

/**
 * The type Easy repository cannot remove directory interceptor exception.
 */
public class EasyRepositoryCannotRemoveDirectoryInterceptorException extends InterceptorException {
    /**
     * Instantiates a new Easy repository cannot remove directory interceptor exception.
     *
     * @param message the message
     */
    public EasyRepositoryCannotRemoveDirectoryInterceptorException(String message) {
        super(message);
    }
}

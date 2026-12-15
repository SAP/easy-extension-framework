/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.interceptor.InterceptorException;

/**
 * Thrown when an attempt is made to remove a system-locked item (an {@code EasySystemGitRepository} or an
 * extension belonging to one) while system item locking is enabled.
 */
public class EasySystemItemLockedInterceptorException extends InterceptorException {
    /**
     * Instantiates a new Easy system item locked interceptor exception.
     *
     * @param message the message
     */
    public EasySystemItemLockedInterceptorException(String message) {
        super(message);
    }
}

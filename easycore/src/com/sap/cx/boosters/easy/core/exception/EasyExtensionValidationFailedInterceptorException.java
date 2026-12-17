/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.interceptor.InterceptorException;

/**
 * Thrown when an {@link com.sap.cx.boosters.easy.core.model.EasyExtensionModel} fails validation.
 */
public class EasyExtensionValidationFailedInterceptorException extends InterceptorException {

    public EasyExtensionValidationFailedInterceptorException(final String message) {
        super(message);
    }
}

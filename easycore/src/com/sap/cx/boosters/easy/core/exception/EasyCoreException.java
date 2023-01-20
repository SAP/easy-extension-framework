/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.exceptions.BusinessException;

/**
 * The type Easy core exception.
 */
public class EasyCoreException extends BusinessException {

    private static final long serialVersionUID = 1L;

    /**
     * Instantiates a new Easy core exception.
     *
     * @param message the message
     * @param cause   the cause
     */
    public EasyCoreException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Instantiates a new Easy core exception.
     *
     * @param message the message
     */
    public EasyCoreException(String message) {
        super(message);
    }
}

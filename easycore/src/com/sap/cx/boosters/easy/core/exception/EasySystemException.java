/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

import de.hybris.platform.servicelayer.exceptions.SystemException;

import java.io.Serial;

/**
 * The type Easy system exception.
 */
public class EasySystemException extends SystemException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Instantiates a new Easy system exception.
     *
     * @param message the message
     * @param cause   the cause
     */
    public EasySystemException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Instantiates a new Easy system exception.
     *
     * @param message the message
     */
    public EasySystemException(String message) {
        super(message);
    }
}

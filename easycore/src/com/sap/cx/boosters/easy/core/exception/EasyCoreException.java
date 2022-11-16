/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.exception;

public class EasyCoreException extends Exception{

    private static final long serialVersionUID = 1L;

    public EasyCoreException(String message, Throwable cause) {
        super(message, cause);
    }

    public EasyCoreException(String message) {
        super(message);
    }
}

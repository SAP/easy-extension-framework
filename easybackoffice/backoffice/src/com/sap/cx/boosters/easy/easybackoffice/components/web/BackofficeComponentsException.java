/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

/**
 * The Backoffice components of an easy extension can't be installed. The message is for the developer of the extension and names the file.
 */
public class BackofficeComponentsException extends RuntimeException {

    public BackofficeComponentsException(final String message) {
        super(message);
    }

    public BackofficeComponentsException(final String message, final Throwable cause) {
        super(message, cause);
    }

}

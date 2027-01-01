/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

/**
 * The Admin API is switched off, or the caller does not have the right for it.
 */
class EasyAdminApiForbiddenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    EasyAdminApiForbiddenException(final String message) {
        super(message);
    }
}

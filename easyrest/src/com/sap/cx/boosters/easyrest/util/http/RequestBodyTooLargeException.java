/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.util.http;

/** The body of a request is larger than the property <code>easyrest.request.body.maxsize</code> allows. */
public class RequestBodyTooLargeException extends RuntimeException {

    public RequestBodyTooLargeException(final long maxSize) {
        super(String.format("The body of the request has more than %d bytes", maxSize));
    }
}

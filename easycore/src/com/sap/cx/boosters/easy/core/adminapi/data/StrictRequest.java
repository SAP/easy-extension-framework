/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * A body that refuses unknown fields. A wrong name would otherwise be ignored, and for example an extension that should be
 * left out would be installed.
 */
public abstract class StrictRequest {

    /**
     * Called for each field that the class does not have.
     *
     * @param name  the name of the field
     * @param value its value
     */
    @JsonAnySetter
    public void refuseUnknownField(final String name, final Object value) {
        throw new UnknownFieldException(name);
    }

    /**
     * The body has a field that the request does not know.
     */
    public static class UnknownFieldException extends IllegalArgumentException {

        private static final long serialVersionUID = 1L;

        UnknownFieldException(final String name) {
            super("The body has an unknown field '" + name + "'.");
        }
    }
}

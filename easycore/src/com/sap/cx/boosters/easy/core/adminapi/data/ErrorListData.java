/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * The answer to a request that was refused or has failed.
 */
@Schema(name = "EasyErrorList")
public record ErrorListData(List<ErrorData> errors) {

    /**
     * One reason.
     */
    @Schema(name = "EasyError")
    public record ErrorData(
            @Schema(description = "For programs, for example ConflictError") String type,
            @Schema(description = "For people") String message) {
    }

    /**
     * @param type    the type of the error
     * @param message the reason
     * @return the answer
     */
    public static ErrorListData of(final String type, final String message) {
        return new ErrorListData(List.of(new ErrorData(type, message)));
    }
}

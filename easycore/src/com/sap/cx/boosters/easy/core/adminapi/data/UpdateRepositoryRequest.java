/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The optional body of an update of a repository.
 */
@Schema(name = "EasyUpdateRepositoryRequest")
public class UpdateRepositoryRequest extends StrictRequest {

    @Schema(description = "The release that a system repository changes to. Without it, the repository keeps its release or branch", example = "v2612.0.0.2")
    private String release;

    public String getRelease() {
        return release;
    }

    public void setRelease(final String release) {
        this.release = release;
    }
}

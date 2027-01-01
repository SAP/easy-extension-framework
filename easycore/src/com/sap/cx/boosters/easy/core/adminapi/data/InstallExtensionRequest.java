/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/**
 * The optional body of the installation of an extension.
 */
@Schema(name = "EasyInstallExtensionRequest")
public class InstallExtensionRequest extends StrictRequest {

    @Schema(description = "All settings of the extension. Without it, those of the last installation are used", example = "{\"site\": \"electronics\"}")
    private Map<String, Object> configuration;

    public Map<String, Object> getConfiguration() {
        return configuration;
    }

    public void setConfiguration(final Map<String, Object> configuration) {
        this.configuration = configuration;
    }
}

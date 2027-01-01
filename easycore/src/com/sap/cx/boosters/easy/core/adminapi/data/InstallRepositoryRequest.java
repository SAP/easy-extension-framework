/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;
import java.util.Set;

/**
 * The optional body of the installation of all extensions of a repository.
 */
@Schema(name = "EasyInstallRepositoryRequest")
public class InstallRepositoryRequest extends StrictRequest {

    @Schema(description = "The ids of extensions that are left out", example = "[\"demo\"]")
    private Set<String> exclude;

    @Schema(description = "The settings of the extensions that need some, by the id of the extension", example = "{\"shop\": {\"site\": \"electronics\"}}")
    private Map<String, Map<String, Object>> configurations;

    public Set<String> getExclude() {
        return exclude;
    }

    public void setExclude(final Set<String> exclude) {
        this.exclude = exclude;
    }

    public Map<String, Map<String, Object>> getConfigurations() {
        return configurations;
    }

    public void setConfigurations(final Map<String, Map<String, Object>> configurations) {
        this.configurations = configurations;
    }
}

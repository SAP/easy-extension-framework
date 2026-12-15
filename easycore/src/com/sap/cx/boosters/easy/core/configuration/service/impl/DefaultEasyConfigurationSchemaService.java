/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationSchemaService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DefaultEasyConfigurationSchemaService implements EasyConfigurationSchemaService {

    private List<EasyConfigurationSchemaProvider> easyConfigurationSchemaProviders;
    public Map<String, Object> getVariables() {

        final Map<String, Object> variables = new HashMap<>();

        for (final EasyConfigurationSchemaProvider configurationSchemaProvider : easyConfigurationSchemaProviders) {
            variables.putAll(configurationSchemaProvider.getVariables());
        }

        return variables;
    }

    public void setEasyConfigurationSchemaProviders(final List<EasyConfigurationSchemaProvider> easyConfigurationSchemaProviders) {
        this.easyConfigurationSchemaProviders = easyConfigurationSchemaProviders;
    }

}

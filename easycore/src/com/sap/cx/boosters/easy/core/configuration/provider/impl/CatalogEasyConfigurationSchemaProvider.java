package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;

import java.util.HashMap;
import java.util.Map;

public class CatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    public Map<String, Object> getVariables() {
        Map<String, Object> variables = new HashMap<String, Object>();
        //@TODO Implement

        variables.put("catalogId", "8796093055577,8796093055578");
        variables.put("catalogName", "[\"apparelProductCatalog-Stage\",\"apparelProductCatalog-Online\"]");
        return variables;
    }
    
}

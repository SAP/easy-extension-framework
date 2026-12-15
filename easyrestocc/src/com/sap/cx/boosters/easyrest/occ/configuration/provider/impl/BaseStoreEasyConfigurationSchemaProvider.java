package com.sap.cx.boosters.easyrest.occ.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.store.BaseStoreModel;
import de.hybris.platform.store.services.BaseStoreService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BaseStoreEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    private BaseStoreService baseStoreService;

    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<>();

        List<BaseStoreModel> allBaseStores = baseStoreService.getAllBaseStores();

        StringBuilder baseStoreUids = new StringBuilder();
        StringBuilder baseStoreNames = new StringBuilder();

        allBaseStores.forEach(baseStore -> {
            if (!baseStoreUids.isEmpty()) {
                baseStoreUids.append(",");
                baseStoreNames.append(",");
            }

            baseStoreUids.append("\"").append(baseStore.getUid()).append("\"");
            baseStoreNames.append("\"").append(baseStore.getName()).append("\"");
        });

        variables.put("baseStoreUids", baseStoreUids.toString());
        variables.put("baseStoreNames", baseStoreNames.toString());
        return variables;
    }

    public void setBaseStoreService(BaseStoreService baseStoreService) {
        this.baseStoreService = baseStoreService;
    }
}

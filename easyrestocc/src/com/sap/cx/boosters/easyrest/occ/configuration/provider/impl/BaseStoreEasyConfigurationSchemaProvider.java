package com.sap.cx.boosters.easyrest.occ.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.store.BaseStoreModel;
import de.hybris.platform.store.services.BaseStoreService;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

public class BaseStoreEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    BaseStoreService baseStoreService;
    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        List<BaseStoreModel> allBaseStores = baseStoreService.getAllBaseStores();

        StringBuffer baseStoreUids = new StringBuffer();
        StringBuffer baseStoreNames = new StringBuffer();

        allBaseStores.stream().forEach( baseStore -> {
            if (baseStoreUids.length() > 0) {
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

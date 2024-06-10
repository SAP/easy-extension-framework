package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.catalog.CatalogVersionService;
import de.hybris.platform.catalog.model.CatalogVersionModel;

import java.util.*;
import java.util.stream.Collectors;

public class CatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    CatalogVersionService catalogVersionService;
    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        Collection<CatalogVersionModel> catalogVersions = catalogVersionService.getAllCatalogVersionsOfType(CatalogVersionModel.class);

        StringBuffer catalogVersionPks = new StringBuffer();
        StringBuffer catalogNames = new StringBuffer();

        catalogVersions.stream().forEach( catalogVersion -> {
            if (catalogVersionPks.length() > 0) {
                catalogVersionPks.append(",");
                catalogNames.append(",");
            }

            catalogVersionPks.append(String.valueOf(catalogVersion.getPk()));
            String catalogName = "\"" + catalogVersion.getCatalog().getName() + "-" + catalogVersion.getVersion() + "\"";
            catalogNames.append(catalogName);

        });

        variables.put("catalogIds", catalogVersionPks.toString());
        variables.put("catalogNames", catalogNames.toString());
        return variables;
    }

    public void setCatalogVersionService(CatalogVersionService catalogVersionService) {
        this.catalogVersionService = catalogVersionService;
    }
}

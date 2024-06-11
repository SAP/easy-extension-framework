package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.catalog.CatalogVersionService;
import de.hybris.platform.catalog.model.CatalogVersionModel;
import de.hybris.platform.catalog.model.classification.ClassificationSystemModel;
import de.hybris.platform.cms2.model.contents.ContentCatalogModel;

import java.util.*;

public class CatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    CatalogVersionService catalogVersionService;
    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        Collection<CatalogVersionModel> catalogVersions = catalogVersionService.getAllCatalogVersionsOfType(CatalogVersionModel.class);

        StringBuffer catalogIds = new StringBuffer();
        StringBuffer catalogNames = new StringBuffer();

        catalogVersions.stream()
                .filter(catalogVersion -> !(catalogVersion.getCatalog() instanceof ClassificationSystemModel) && !(catalogVersion.getCatalog() instanceof ContentCatalogModel))
                .forEach( catalogVersion -> {
                    if (catalogIds.length() > 0) {
                        catalogIds.append(",");
                        catalogNames.append(",");
                    }

                    catalogIds.append("\"").append(catalogVersion.getCatalog().getId()).append("-").append(catalogVersion.getVersion()).append("\"");
                    catalogNames.append("\"").append(catalogVersion.getCatalog().getName()).append("-").append(catalogVersion.getVersion()).append( "\"");
        });

        variables.put("catalogIds", catalogIds.toString());
        variables.put("catalogNames", catalogNames.toString());
        return variables;
    }

    public void setCatalogVersionService(CatalogVersionService catalogVersionService) {
        this.catalogVersionService = catalogVersionService;
    }
}

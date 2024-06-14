package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.catalog.CatalogVersionService;
import de.hybris.platform.catalog.model.CatalogVersionModel;
import de.hybris.platform.catalog.model.classification.ClassificationSystemModel;
import de.hybris.platform.cms2.model.contents.ContentCatalogModel;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ContentCatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    CatalogVersionService catalogVersionService;
    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        Collection<CatalogVersionModel> catalogVersions = catalogVersionService.getAllCatalogVersionsOfType(CatalogVersionModel.class);

        StringBuffer contentCatalogIds = new StringBuffer();
        StringBuffer catalogNames = new StringBuffer();

        catalogVersions.stream()
                .filter(catalogVersion -> catalogVersion.getCatalog() instanceof ContentCatalogModel )
                .forEach( catalogVersion -> {
                    if (contentCatalogIds.length() > 0) {
                        contentCatalogIds.append(",");
                        catalogNames.append(",");
                    }

                    contentCatalogIds.append("\"").append(catalogVersion.getCatalog().getId()).append("-").append(catalogVersion.getVersion()).append("\"");
                    catalogNames.append("\"").append(catalogVersion.getCatalog().getName()).append("-").append(catalogVersion.getVersion()).append("\"");
        });

        variables.put("contentCatalogIds", contentCatalogIds.toString());
        variables.put("contentCatalogNames", catalogNames.toString());
        return variables;
    }

    public void setCatalogVersionService(CatalogVersionService catalogVersionService) {
        this.catalogVersionService = catalogVersionService;
    }
}

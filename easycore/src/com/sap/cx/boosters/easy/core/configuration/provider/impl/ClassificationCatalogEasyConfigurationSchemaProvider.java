package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.catalog.CatalogVersionService;
import de.hybris.platform.catalog.model.classification.ClassificationSystemVersionModel;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ClassificationCatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    CatalogVersionService catalogVersionService;
    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        Collection<ClassificationSystemVersionModel> catalogVersions = catalogVersionService.getAllCatalogVersionsOfType(ClassificationSystemVersionModel.class);

        StringBuffer classificationCatalogIds = new StringBuffer();
        StringBuffer classificationCatalogNames = new StringBuffer();

        catalogVersions.stream().forEach( catalogVersion -> {
            if (classificationCatalogIds.length() > 0) {
                classificationCatalogIds.append(",");
                classificationCatalogNames.append(",");
            }

            classificationCatalogIds.append("\"").append(catalogVersion.getCatalog().getId()).append("-").append(catalogVersion.getVersion()).append("\"");
            classificationCatalogNames.append("\"").append(catalogVersion.getCatalog().getName()).append("-").append(catalogVersion.getVersion()).append( "\"");

        });

        variables.put("classificationCatalogIds", classificationCatalogIds.toString());
        variables.put("classificationCatalogNames", classificationCatalogNames.toString());
        return variables;
    }

    public void setCatalogVersionService(CatalogVersionService catalogVersionService) {
        this.catalogVersionService = catalogVersionService;
    }
}

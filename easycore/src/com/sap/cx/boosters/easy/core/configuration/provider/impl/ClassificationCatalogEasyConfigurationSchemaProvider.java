package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import de.hybris.platform.catalog.model.CatalogVersionModel;
import de.hybris.platform.catalog.model.classification.ClassificationSystemModel;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ClassificationCatalogEasyConfigurationSchemaProvider extends CatalogEasyConfigurationSchemaProvider {

    @Override
    protected Map<String, String> getCatalogVariables(String catalogIds, String catalogNames) {
        Map<String, String> variables = new HashMap<>();

        variables.put("classificationCatalogIds", catalogIds);
        variables.put("classificationCatalogNames", catalogNames);

        return variables;
    }

    @Override
    protected Collection<CatalogVersionModel> filterCatalogVersions(Collection<CatalogVersionModel> catalogVersions) {
        return catalogVersions.stream().filter(catalogVersion -> catalogVersion.getCatalog() instanceof ClassificationSystemModel).toList();
    }
}

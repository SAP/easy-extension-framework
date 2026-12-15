package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import de.hybris.platform.catalog.model.CatalogModel;
import de.hybris.platform.cms2.model.contents.ContentCatalogModel;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ContentCatalogEasyConfigurationSchemaProvider extends CatalogEasyConfigurationSchemaProvider {

    @Override
    protected Map<String, String> getCatalogVariables(final String catalogIds, final String catalogNames) {
        final Map<String, String> variables = new HashMap<>();

        variables.put("contentCatalogIds", catalogIds);
        variables.put("contentCatalogNames", catalogNames);

        return variables;
    }

    @Override
    protected Collection<CatalogModel> filterCatalogs(final Collection<CatalogModel> catalogs) {
        return catalogs.stream().filter(ContentCatalogModel.class::isInstance).toList();
    }
}

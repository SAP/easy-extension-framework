package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.catalog.CatalogService;
import de.hybris.platform.catalog.model.CatalogModel;
import de.hybris.platform.catalog.model.classification.ClassificationSystemModel;
import de.hybris.platform.cms2.model.contents.ContentCatalogModel;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class CatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {

    private CatalogService catalogService;

    @Override
    public Map<String, String> getVariables() {

        final Collection<CatalogModel> catalogs = catalogService.getAllCatalogsOfType(CatalogModel.class);

        final StringBuilder catalogIds = new StringBuilder();
        final StringBuilder catalogNames = new StringBuilder();

        this.filterCatalogs(catalogs).forEach(catalog -> {
            if (!catalogIds.isEmpty()) {
                catalogIds.append(",");
                catalogNames.append(",");
            }

            catalogIds.append("\"").append(catalog.getId()).append("\"");
            catalogNames.append("\"").append(catalog.getName()).append("\"");
        });

        return this.getCatalogVariables(catalogIds.toString(), catalogNames.toString());
    }

    protected Map<String, String> getCatalogVariables(final String catalogIds, final String catalogNames) {
        final Map<String, String> variables = new HashMap<>();

        variables.put("catalogIds", catalogIds);
        variables.put("catalogNames", catalogNames);

        return variables;
    }

    protected Collection<CatalogModel> filterCatalogs(final Collection<CatalogModel> catalogs) {
        return catalogs.stream().filter(catalog -> !(catalog instanceof ClassificationSystemModel) && !(catalog instanceof ContentCatalogModel)).toList();
    }

    public void setCatalogService(final CatalogService catalogService) {
        this.catalogService = catalogService;
    }
}

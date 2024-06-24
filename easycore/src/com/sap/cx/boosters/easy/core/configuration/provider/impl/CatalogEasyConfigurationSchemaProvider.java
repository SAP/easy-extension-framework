package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.catalog.CatalogVersionService;
import de.hybris.platform.catalog.model.CatalogVersionModel;
import de.hybris.platform.catalog.model.classification.ClassificationSystemModel;
import de.hybris.platform.cms2.model.contents.ContentCatalogModel;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class CatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {

    private CatalogVersionService catalogVersionService;

    @Override
    public Map<String, String> getVariables() {

        Collection<CatalogVersionModel> catalogVersions = catalogVersionService.getAllCatalogVersionsOfType(CatalogVersionModel.class);

        StringBuilder catalogIds = new StringBuilder();
        StringBuilder catalogNames = new StringBuilder();

        this.filterCatalogVersions(catalogVersions).forEach(catalogVersion -> {
            if (!catalogIds.isEmpty()) {
                catalogIds.append(",");
                catalogNames.append(",");
            }

            catalogIds.append("\"").append(catalogVersion.getCatalog().getId()).append("-").append(catalogVersion.getVersion()).append("\"");
            catalogNames.append("\"").append(catalogVersion.getCatalog().getName()).append("-").append(catalogVersion.getVersion()).append("\"");
        });

        return this.getCatalogVariables(catalogIds.toString(), catalogNames.toString());
    }

    protected Map<String, String> getCatalogVariables(String catalogIds, String catalogNames) {
        Map<String, String> variables = new HashMap<>();

        variables.put("catalogIds", catalogIds);
        variables.put("catalogNames", catalogNames);

        return variables;
    }

    protected Collection<CatalogVersionModel> filterCatalogVersions(Collection<CatalogVersionModel> catalogVersions) {
        return catalogVersions.stream().filter(catalogVersion -> !(catalogVersion.getCatalog() instanceof ClassificationSystemModel) && !(catalogVersion.getCatalog() instanceof ContentCatalogModel)).toList();
    }

    public void setCatalogVersionService(CatalogVersionService catalogVersionService) {
        this.catalogVersionService = catalogVersionService;
    }
}

package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.catalog.CatalogService;
import de.hybris.platform.catalog.model.CatalogModel;
import de.hybris.platform.catalog.model.classification.ClassificationSystemModel;
import de.hybris.platform.cms2.model.contents.ContentCatalogModel;
import de.hybris.platform.servicelayer.session.SessionExecutionBody;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.user.UserService;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class CatalogEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {

    private CatalogService catalogService;

    private SessionService sessionService;

    private UserService userService;

    @Override
    public Map<String, String> getVariables() {

        Collection<CatalogModel> catalogs = sessionService.executeInLocalView(new SessionExecutionBody() {
            @Override
            public Object execute() {

                return catalogService.getAllCatalogsOfType(CatalogModel.class);
            }
        }, userService.getAdminUser());

        StringBuilder catalogIds = new StringBuilder();
        StringBuilder catalogNames = new StringBuilder();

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

    protected Map<String, String> getCatalogVariables(String catalogIds, String catalogNames) {
        Map<String, String> variables = new HashMap<>();

        variables.put("catalogIds", catalogIds);
        variables.put("catalogNames", catalogNames);

        return variables;
    }

    protected Collection<CatalogModel> filterCatalogs(Collection<CatalogModel> catalogs) {
        return catalogs.stream().filter(catalog -> !(catalog instanceof ClassificationSystemModel) && !(catalog instanceof ContentCatalogModel)).toList();
    }

    public void setCatalogService(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }
}

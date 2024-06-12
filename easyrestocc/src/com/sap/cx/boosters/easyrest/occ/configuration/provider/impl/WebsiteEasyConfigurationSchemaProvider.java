package com.sap.cx.boosters.easyrest.occ.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.cms2.model.site.CMSSiteModel;
import de.hybris.platform.cms2.servicelayer.services.CMSSiteService;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class WebsiteEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    private CMSSiteService cmsSiteService;

    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        Collection<CMSSiteModel> catalogVersions = cmsSiteService.getSites();

        StringBuffer websiteUids = new StringBuffer();
        StringBuffer websiteNames = new StringBuffer();

        catalogVersions.stream().forEach( cmsSite -> {
            if (websiteUids.length() > 0) {
                websiteUids.append(",");
                websiteNames.append(",");
            }

            websiteUids.append("\"").append(cmsSite.getUid()).append("\"");
            websiteNames.append("\"").append(cmsSite.getName()).append("\"");

        });

        variables.put("websiteUids", websiteUids.toString());
        variables.put("websiteNames", websiteNames.toString());
        return variables;
    }

    public void setCmsSiteService(CMSSiteService cmsSiteService) {
        this.cmsSiteService = cmsSiteService;
    }

}

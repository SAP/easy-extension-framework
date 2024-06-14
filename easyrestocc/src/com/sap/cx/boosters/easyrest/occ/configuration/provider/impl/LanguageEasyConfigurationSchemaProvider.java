package com.sap.cx.boosters.easyrest.occ.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.commerceservices.i18n.CommerceCommonI18NService;
import de.hybris.platform.core.model.c2l.LanguageModel;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LanguageEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    CommerceCommonI18NService commerceCommonI18NService;
    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        Collection<LanguageModel> languages = commerceCommonI18NService.getAllLanguages();

        StringBuffer languageIsocodes = new StringBuffer();
        StringBuffer languageNames = new StringBuffer();

        languages.stream().forEach( language -> {
            if (languageIsocodes.length() > 0) {
                languageIsocodes.append(",");
                languageNames.append(",");
            }

            languageIsocodes.append("\"").append(language.getIsocode()).append("\"");
            languageNames.append("\"").append(language.getName()).append("\"");

        });

        variables.put("languageIsocodes", languageIsocodes.toString());
        variables.put("languageNames", languageNames.toString());
        return variables;
    }

    public void setCommerceCommonI18NService(CommerceCommonI18NService commerceCommonI18NService) {
        this.commerceCommonI18NService = commerceCommonI18NService;
    }
}

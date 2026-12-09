package com.sap.cx.boosters.easyrest.occ.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.commerceservices.i18n.CommerceCommonI18NService;
import de.hybris.platform.core.model.c2l.CurrencyModel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CurrencyEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    private CommerceCommonI18NService commerceCommonI18NService;

    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<>();

        List<CurrencyModel> currencies = commerceCommonI18NService.getAllCurrencies();

        StringBuilder currencyIsocodes = new StringBuilder();
        StringBuilder currencyNames = new StringBuilder();

        currencies.forEach(currency -> {
            if (!currencyIsocodes.isEmpty()) {
                currencyIsocodes.append(",");
                currencyNames.append(",");
            }

            currencyIsocodes.append("\"").append(currency.getIsocode()).append("\"");
            currencyNames.append("\"").append(currency.getName()).append("\"");

        });

        variables.put("currencyIsocodes", currencyIsocodes.toString());
        variables.put("currencyNames", currencyNames.toString());
        return variables;
    }

    public void setCommerceCommonI18NService(CommerceCommonI18NService commerceCommonI18NService) {
        this.commerceCommonI18NService = commerceCommonI18NService;
    }
}

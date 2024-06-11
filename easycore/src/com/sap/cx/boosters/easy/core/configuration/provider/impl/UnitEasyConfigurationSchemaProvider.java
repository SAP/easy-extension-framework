package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.core.model.product.UnitModel;
import de.hybris.platform.product.UnitService;

import java.util.*;

public class UnitEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {
    UnitService unitService;
    public Map<String, String> getVariables() {
        Map<String, String> variables = new HashMap<String, String>();

        Set<UnitModel> units = unitService.getAllUnits();

        StringBuffer unitCodes = new StringBuffer();
        StringBuffer unitNames = new StringBuffer();

        units.stream().forEach( unit -> {
            if (unitCodes.length() > 0) {
                unitCodes.append(",");
                unitNames.append(",");
            }

            unitCodes.append("\"").append(unit.getCode()).append("\"");
            unitNames.append("\"").append(unit.getName()).append("\"");

        });

        variables.put("unitCodes", unitCodes.toString());
        variables.put("unitNames", unitNames.toString());
        return variables;
    }

    public void setUnitService(UnitService unitService) {
        this.unitService = unitService;
    }
}

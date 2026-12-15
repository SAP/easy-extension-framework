package com.sap.cx.boosters.easy.core.configuration.provider.impl;

import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import de.hybris.platform.core.model.product.UnitModel;
import de.hybris.platform.product.UnitService;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class UnitEasyConfigurationSchemaProvider implements EasyConfigurationSchemaProvider {

    private UnitService unitService;

    @Override
    public Map<String, String> getVariables() {
        final Map<String, String> variables = new HashMap<>();

        final Set<UnitModel> units = unitService.getAllUnits();

        final StringBuilder unitCodes = new StringBuilder();
        final StringBuilder unitNames = new StringBuilder();

        units.forEach(unit -> {
            if (!unitCodes.isEmpty()) {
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

    public void setUnitService(final UnitService unitService) {
        this.unitService = unitService;
    }
}

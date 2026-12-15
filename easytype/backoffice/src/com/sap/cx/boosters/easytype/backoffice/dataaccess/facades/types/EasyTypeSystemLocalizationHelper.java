/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.backoffice.dataaccess.facades.types;

import com.hybris.backoffice.cockpitng.dataaccess.facades.type.DefaultTypeSystemLocalizationHelper;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class EasyTypeSystemLocalizationHelper extends DefaultTypeSystemLocalizationHelper {

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    protected Map<Locale, String> findAttributeLocalization(AttributeDescriptorModel attributeDescriptor, String attributeName) {
        if (easyTypesRegistry.getEasyTypes().keySet().contains(attributeDescriptor.getEnclosingType().getCode())) {
            Map<Locale, String> attributeLocalization = new HashMap<>();
            this.loadLocalesMap().forEach((key, value) -> attributeLocalization.put(value,
                    attributeDescriptor.getProperty(attributeName,
                    value)));
            if(!attributeLocalization.isEmpty()){
                return attributeLocalization;
            }
        }
        return super.findAttributeLocalization(attributeDescriptor, attributeName);
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }
}

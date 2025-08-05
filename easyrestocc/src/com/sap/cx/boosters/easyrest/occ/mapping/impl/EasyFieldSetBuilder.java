package com.sap.cx.boosters.easyrest.occ.mapping.impl;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.config.impl.DefaultConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.webservicescommons.mapping.impl.DefaultFieldSetBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Type;

public class EasyFieldSetBuilder extends DefaultFieldSetBuilder {

    private static final Logger LOG = LoggerFactory.getLogger(EasyFieldSetBuilder.class);

    private ConfigurationService configurationService;

    @Override
    protected Type getFieldType(String fieldName, Class objectClass) {
        try {
            return super.getFieldType(fieldName, objectClass);
        } catch (ConversionException conversionException) {
            String property = "easy.occ.field.type." + objectClass.getCanonicalName() + "." + fieldName;
            if (configurationService.getConfiguration().containsKey(property)) {
                LOG.info("{} of class {} is an field defined by Easy. Retrieving it's type..", fieldName, objectClass.getCanonicalName());
                try {
                    return Class.forName(configurationService.getConfiguration().getString(property));
                } catch (ClassNotFoundException ignored) {
                    throw conversionException;
                }
            } else {
                throw conversionException;
            }
        }
    }

    public void setConfigurationService(DefaultConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}

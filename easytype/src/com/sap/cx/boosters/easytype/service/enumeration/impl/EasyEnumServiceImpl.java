/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.enumeration.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.enums.data.EnumValueType;
import com.sap.cx.boosters.easytype.service.AbstractEasyTypeService;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.enumeration.EnumerationValueModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.interceptor.impl.InterceptorExecutionPolicy;
import de.hybris.platform.servicelayer.session.SessionExecutionBody;
import de.hybris.platform.servicelayer.session.SessionService;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Set;

/**
 * The type Easy enum service.
 */
public class EasyEnumServiceImpl extends AbstractEasyTypeService<EnumType, EnumerationMetaTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEnumServiceImpl.class);

    private SessionService sessionService;

    @Override
    public EnumerationMetaTypeModel createOrUpdate(EnumType type) {
        EnumerationMetaTypeModel enumerationType;
        String enumTypeCode = type.getCode();
        try {
            enumerationType = typeService.getEnumerationTypeForCode(enumTypeCode);
            LOG.info("An enumeration with code '{}' already exists, ignoring creation...", enumTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing enumeration found with code '{}', creating new ...", enumTypeCode);
            enumerationType = modelService.create(EnumerationMetaTypeModel.class);
            enumerationType.setCode(enumTypeCode);

            updateNameAndDescription(type, enumerationType, type.getCode());

            enumerationType.setCatalogItemType(false);
            enumerationType.setGenerate(true);
            enumerationType.setAutocreate(true);
            enumerationType.setSingleton(false);
            enumerationType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            enumerationType.setValueType(typeService.getComposedTypeForCode(EnumerationValueModel._TYPECODE));
            modelService.save(enumerationType);
            LOG.info("Enumeration '{}'  created...", enumTypeCode);
        }

        // Create enum values for enumeration

        if (CollectionUtils.isNotEmpty(type.getValues())) {
            LOG.debug("Creating enum values for enumeration '{}' ...", enumTypeCode);
            type.getValues().forEach(enumValue -> createEnumValue(enumTypeCode, enumValue));
            LOG.debug("Non existing enum values (if any) for enumeration '{}' created ...", enumTypeCode);
        }

        easyTypesRegistry.registerEasyType(enumTypeCode);
        return enumerationType;
    }

    private void createEnumValue(String enumTypeCode, EnumValueType enumValue) {
        final EnumerationValueModel enumerationValue;
        String enumValueCode = enumValue.getCode();
        try {
            typeService.getEnumerationValue(enumTypeCode, enumValueCode);
            LOG.info("An enumeration value with code '{}' already exists for type '{}', ignoring creation...",
                    enumValueCode, enumTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing enumeration value with code '{}' found for type '{}', creating new ...", enumValueCode, enumTypeCode);
            enumerationValue = modelService.create(enumTypeCode);
            enumerationValue.setCode(enumValueCode);
            enumerationValue.setCodeLowerCase(enumValueCode.toLowerCase());

            enumValue.getName().forEach(nameConfig ->
                    enumerationValue.setName(nameConfig.getValue(),
                            commonI18NService.getLocaleForIsoCode(nameConfig.getLang())));

            enumerationValue.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            saveEnumValue(enumTypeCode, enumerationValue);
            LOG.info("Enumeration value '{}'  created for type '{}'.", enumValueCode, enumTypeCode);
        }
    }

    /**
     * Two enumerations can have a value with the same code. The check for unique attributes does not know that:
     * it looks for the code in all enumerations. The value is not in this enumeration, so it is saved without that check.
     */
    private void saveEnumValue(String enumTypeCode, EnumerationValueModel enumerationValue) {
        sessionService.executeInLocalViewWithParams(
                Map.of(InterceptorExecutionPolicy.DISABLED_UNIQUE_ATTRIBUTE_VALIDATOR_FOR_ITEM_TYPES, Set.of(enumTypeCode)),
                new SessionExecutionBody() {
                    @Override
                    public void executeWithoutResult() {
                        modelService.save(enumerationValue);
                    }
                });
    }

    /**
     * Sets session service.
     *
     * @param sessionService the session service
     */
    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }

}

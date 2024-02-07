/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.enumeration.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.enums.data.EnumValueType;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.enumeration.EnumerationValueModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The type Easy enum service.
 */
public class EasyEnumServiceImpl implements EasyTypeService<EnumType, EnumerationMetaTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEnumServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    public EnumerationMetaTypeModel createOrUpdate(EnumType enumTypeDefinition) {
        String enumTypeCode = enumTypeDefinition.getCode();
        EnumerationMetaTypeModel enumerationType;
        try {
            enumerationType = typeService.getEnumerationTypeForCode(enumTypeCode);
            LOG.info("An enumeration with code '{}' already exists, ignoring creation...", enumTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing enumeration found with code '{}', creating new ...", enumTypeCode);
            EnumerationMetaTypeModel enumerationTypeToCreate = modelService.create(EnumerationMetaTypeModel.class);
            enumerationTypeToCreate.setCode(enumTypeCode);
            if (CollectionUtils.isNotEmpty(enumTypeDefinition.getName())) {
                enumTypeDefinition.getName().forEach(config -> enumerationTypeToCreate.setName(config.getValue(),
                        commonI18NService.getLocaleForIsoCode(config.getLang())));
            }
            enumerationTypeToCreate.setCatalogItemType(false);
            enumerationTypeToCreate.setGenerate(true);
            enumerationTypeToCreate.setAutocreate(true);
            enumerationTypeToCreate.setSingleton(false);
            enumerationTypeToCreate.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            enumerationTypeToCreate.setValueType(typeService.getComposedTypeForCode(EnumerationValueModel._TYPECODE));
            modelService.save(enumerationTypeToCreate);
            enumerationType = enumerationTypeToCreate;
            LOG.info("Enumeration '{}'  created...", enumTypeCode);
        }

        // Create enum values for enumeration
        LOG.debug("Creating enum values for enumeration '{}' ...", enumTypeCode);
        enumTypeDefinition.getValues().forEach(enumValue -> createEnumValue(enumTypeCode, enumValue));
        LOG.debug("Non existing enum values (if any) for enumeration '{}' created ...", enumTypeCode);

        easyTypesRegistry.registerEasyType(enumTypeCode);
        return enumerationType;
    }

    private void createEnumValue(String enumTypeCode, EnumValueType enumValueTypeDefinition) {
        String enumValueCode = enumValueTypeDefinition.getCode();
        try {
            typeService.getEnumerationValue(enumTypeCode, enumValueCode);
            LOG.info("An enumeration value with code '{}' already exists for type '{}', ignoring creation...",
                    enumValueCode, enumTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing enumeration value with code '{}' found for type '{}', creating new ...",
                    enumValueCode, enumTypeCode);
            EnumerationValueModel enumerationValue = modelService.create(enumTypeCode);
            enumerationValue.setCode(enumValueCode);
            enumerationValue.setCodeLowerCase(enumValueCode.toLowerCase());
            enumValueTypeDefinition.getName().forEach(config -> enumerationValue.setName(config.getValue(),
                    commonI18NService.getLocaleForIsoCode(config.getLang()))
            );

            enumerationValue.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            modelService.save(enumerationValue);
            LOG.info("Enumeration value '{}'  created for type '{}'.", enumValueCode, enumTypeCode);
        }
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets type service.
     *
     * @param typeService the type service
     */
    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    /**
     * Sets common i 18 n service.
     *
     * @param commonI18NService the common i 18 n service
     */
    public void setCommonI18NService(CommonI18NService commonI18NService) {
        this.commonI18NService = commonI18NService;
    }

    /**
     * Sets easy types registry.
     *
     * @param easyTypesRegistry the easy types registry
     */
    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }
}

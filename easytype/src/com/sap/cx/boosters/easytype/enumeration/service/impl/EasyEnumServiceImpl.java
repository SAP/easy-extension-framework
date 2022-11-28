/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.enumeration.service.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.enumeration.service.EasyEnumService;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.enumeration.EnumerationValueModel;
import de.hybris.platform.core.model.type.TypeManagerManagedModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The type Easy enum service.
 */
public class EasyEnumServiceImpl implements EasyEnumService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEnumServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    public void createOrUpdate(Object object) {
        JSONObject enumType = (JSONObject) object;
        String enumTypeCode = enumType.get(TypeModel.CODE).toString();
        try {
            typeService.getEnumerationTypeForCode(enumTypeCode);
            LOG.debug("An enumeration with code '{}' already exists, ignoring creation...", enumTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing enumeration found with code '{}', creating new ...", enumTypeCode);
            EnumerationMetaTypeModel enumerationType = modelService.create(EnumerationMetaTypeModel.class);
            enumerationType.setCode(enumTypeCode);
            JSONArray names = (JSONArray) enumType.get(TypeManagerManagedModel.NAME);
            names.forEach(nameObject -> {
                JSONObject name = (JSONObject) nameObject;
                enumerationType.setName(name.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(name.get(EasytypeConstants.LANG).toString()));
            });

            enumerationType.setCatalogItemType(false);
            enumerationType.setGenerate(true);
            enumerationType.setAutocreate(true);
            enumerationType.setSingleton(false);
            enumerationType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            enumerationType.setValueType(typeService.getComposedTypeForCode(EnumerationValueModel._TYPECODE));
            modelService.save(enumerationType);
            LOG.debug("Enumeration '{}'  created...", enumTypeCode);
        }

        // Create enum values for enumeration
        LOG.debug("Creating enum values for enumeration '{}' ...", enumTypeCode);
        JSONArray enumValues = (JSONArray) enumType.get("values");
        enumValues.forEach(enumValue -> createEnumValue(enumTypeCode, enumValue));
        LOG.debug("Non existing enum values (if any) for enumeration '{}' created ...", enumTypeCode);

        easyTypesRegistry.registerEasyType(enumTypeCode);
    }

    @Override
    public void createEnumValue(String enumTypeCode, Object object) {
        JSONObject enumValueJSON = (JSONObject) object;
        String enumValueCode = enumValueJSON.get(EnumerationValueModel.CODE).toString();
        try {
            typeService.getEnumerationValue(enumTypeCode, enumValueCode);
            LOG.debug("An enumeration value with code '{}' already exists for type '{}', ignoring creation...",
                    enumValueCode, enumTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing enumeration value with code '{}' found for type '{}', creating new ...",
                    enumValueCode, enumTypeCode);
            EnumerationValueModel enumerationValue = modelService.create(enumTypeCode);
            enumerationValue.setCode(enumValueCode);
            enumerationValue.setCodeLowerCase(enumValueCode.toLowerCase());
            JSONArray names = (JSONArray) enumValueJSON.get(TypeManagerManagedModel.NAME);
            names.forEach(nameObject -> {
                JSONObject name = (JSONObject) nameObject;
                enumerationValue.setName(name.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(name.get(EasytypeConstants.LANG).toString()));
            });

            enumerationValue.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            modelService.save(enumerationValue);
            LOG.debug("Enumeration value '{}'  created for type '{}'.", enumValueCode, enumTypeCode);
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

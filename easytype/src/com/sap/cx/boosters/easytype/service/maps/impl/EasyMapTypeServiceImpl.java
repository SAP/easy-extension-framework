/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.maps.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import com.sap.cx.boosters.easytype.service.collection.impl.EasyCollectionServiceImpl;
import de.hybris.platform.core.model.type.MapTypeModel;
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

public class EasyMapTypeServiceImpl implements EasyTypeService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyCollectionServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    public void createOrUpdate(Object object) {
        JSONObject mapTypeJSON = (JSONObject) object;
        String mapTypeCode = mapTypeJSON.get(TypeModel.CODE).toString();
        try {
            typeService.getTypeForCode(mapTypeCode);
            LOG.debug("A map type with code '{}' already exists, ignoring creation...", mapTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing map type found with code '{}', creating new ...", mapTypeCode);
            MapTypeModel mapType = modelService.create(MapTypeModel.class);
            mapType.setCode(mapTypeCode);
            JSONArray names = (JSONArray) mapTypeJSON.get(TypeManagerManagedModel.NAME);
            names.forEach(nameObject -> {
                JSONObject nameJSONObject = (JSONObject) nameObject;
                mapType.setName(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
                mapType.setDescription(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
            });

            mapType.setArgumentType(typeService.getTypeForCode(mapTypeJSON.get(MapTypeModel.ARGUMENTTYPE).toString()));
            mapType.setReturntype(typeService.getTypeForCode(mapTypeJSON.get(MapTypeModel.RETURNTYPE).toString()));
            mapType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            mapType.setAutocreate(true);
            mapType.setGenerate(false);

            modelService.save(mapType);
            LOG.debug("Map type '{}'  created...", mapTypeCode);
        }
        easyTypesRegistry.registerEasyType(mapTypeCode);
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public void setCommonI18NService(CommonI18NService commonI18NService) {
        this.commonI18NService = commonI18NService;
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }
}

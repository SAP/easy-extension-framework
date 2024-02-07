/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.maps.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.map.data.MapType;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyMapTypeServiceImpl implements EasyTypeService<MapType, MapTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyMapTypeServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    @Override
    public MapTypeModel createOrUpdate(MapType definition) {
        String mapTypeCode = definition.getCode();
        MapTypeModel mapTypeToReturn;
        try {
            mapTypeToReturn = (MapTypeModel) typeService.getTypeForCode(mapTypeCode);
            LOG.info("A map type with code '{}' already exists, ignoring creation...", mapTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing map type found with code '{}', creating new ...", mapTypeCode);
            MapTypeModel mapType = modelService.create(MapTypeModel.class);
            mapType.setCode(mapTypeCode);
            if (CollectionUtils.isNotEmpty(definition.getName())) {
                definition.getName().forEach(config -> {
                    mapType.setName(config.getValue(),
                            commonI18NService.getLocaleForIsoCode(config.getLang()));
                    mapType.setDescription(config.getValue(),
                            commonI18NService.getLocaleForIsoCode(config.getLang()));
                });
            }

            mapType.setArgumentType(typeService.getTypeForCode(definition.getArgumentType()));
            mapType.setReturntype(typeService.getTypeForCode(definition.getReturntype()));
            mapType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            mapType.setAutocreate(true);
            mapType.setGenerate(false);

            modelService.save(mapType);
            mapTypeToReturn = mapType;
            LOG.info("Map type '{}'  created...", mapTypeCode);
        }
        return mapTypeToReturn;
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

}

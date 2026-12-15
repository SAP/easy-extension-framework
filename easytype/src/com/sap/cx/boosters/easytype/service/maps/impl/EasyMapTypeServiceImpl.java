/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.maps.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.map.data.MapType;
import com.sap.cx.boosters.easytype.service.AbstractEasyTypeService;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyMapTypeServiceImpl extends AbstractEasyTypeService<MapType, MapTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyMapTypeServiceImpl.class);

    @Override
    public MapTypeModel createOrUpdate(MapType type) {
        MapTypeModel mapType;
        String mapTypeCode = type.getCode();
        try {
            mapType = (MapTypeModel) typeService.getTypeForCode(mapTypeCode);
            LOG.info("A map type with code '{}' already exists, ignoring creation...", mapTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing map type found with code '{}', creating new ...", mapTypeCode);
            mapType = modelService.create(MapTypeModel.class);
            mapType.setCode(mapTypeCode);

            updateNameAndDescription(type, mapType, mapTypeCode);

            mapType.setArgumentType(typeService.getTypeForCode(type.getArgumentType()));
            mapType.setReturntype(typeService.getTypeForCode(type.getReturntype()));
            mapType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            mapType.setAutocreate(true);
            mapType.setGenerate(false);

            modelService.save(mapType);
            LOG.info("Map type '{}'  created...", mapTypeCode);
        }
        return mapType;
    }

}

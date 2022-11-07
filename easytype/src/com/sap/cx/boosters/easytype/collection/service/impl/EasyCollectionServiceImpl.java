/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.collection.service.impl;

import com.sap.cx.boosters.easytype.collection.service.EasyCollectionService;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.enumeration.service.impl.EasyEnumServiceImpl;
import de.hybris.platform.core.enums.TypeOfCollectionEnum;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyCollectionServiceImpl implements EasyCollectionService {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCollectionServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    @Override
    public void createCollectionType(Object object) {
        JSONObject collectionTypeJSON = (JSONObject) object;
        String collectionTypeCode = collectionTypeJSON.get(EnumerationMetaTypeModel.CODE).toString();

        try {
            TypeModel collectionType = typeService.getTypeForCode(collectionTypeCode);
        } catch (UnknownIdentifierException exception) {
            CollectionTypeModel collectionType = modelService.create(CollectionTypeModel.class);
            collectionType.setCode(collectionTypeCode);
            JSONArray names = (JSONArray) collectionTypeJSON.get(EnumerationMetaTypeModel.NAME);
            names.forEach(nameObject -> {
                JSONObject nameJSONObject = (JSONObject) nameObject;
                collectionType.setName(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
                collectionType.setDescription(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
            });

            collectionType.setElementType(typeService.getTypeForCode(collectionTypeJSON.get(CollectionTypeModel.ELEMENTTYPE).toString()));

            collectionType.setTypeOfCollection(TypeOfCollectionEnum.valueOf(collectionTypeJSON.get(CollectionTypeModel.TYPEOFCOLLECTION).toString().toUpperCase()));
            collectionType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            collectionType.setAutocreate(true);
            collectionType.setGenerate(false);

            modelService.save(collectionType);
        }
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

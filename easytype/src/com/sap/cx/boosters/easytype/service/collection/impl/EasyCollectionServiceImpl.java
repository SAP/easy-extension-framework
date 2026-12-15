/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.collection.impl;

import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.service.AbstractEasyTypeService;
import de.hybris.platform.core.enums.TypeOfCollectionEnum;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The type Easy collection service.
 */
public class EasyCollectionServiceImpl extends AbstractEasyTypeService<Collection, CollectionTypeModel> {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCollectionServiceImpl.class);

    @Override
    public CollectionTypeModel createOrUpdate(Collection type) {
        CollectionTypeModel collectionType;
        String collectionTypeCode = type.getCode();

        try {
            collectionType = (CollectionTypeModel) typeService.getTypeForCode(collectionTypeCode);
            LOG.info("A collection with code '{}' already exists, ignoring creation...", collectionTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing collection found with code '{}', creating new ...", collectionTypeCode);
            collectionType = modelService.create(CollectionTypeModel.class);
            collectionType.setCode(collectionTypeCode);

            updateNameAndDescription(type, collectionType, type.getCode());

            collectionType.setElementType(typeService.getTypeForCode(type.getElementType()));

            collectionType.setTypeOfCollection(TypeOfCollectionEnum.valueOf(type.getTypeOfCollection().toUpperCase()));
            collectionType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            collectionType.setAutocreate(true);
            collectionType.setGenerate(false);

            modelService.save(collectionType);
            LOG.info("Collection '{}'  created...", collectionTypeCode);
        }
        return collectionType;
    }

}

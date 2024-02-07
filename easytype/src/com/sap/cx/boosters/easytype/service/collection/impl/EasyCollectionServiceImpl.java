/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.collection.impl;

import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.platform.core.enums.TypeOfCollectionEnum;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The type Easy collection service.
 */
public class EasyCollectionServiceImpl implements EasyTypeService<Collection, CollectionTypeModel> {
    private static final Logger LOG = LoggerFactory.getLogger(EasyCollectionServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    @Override
    public CollectionTypeModel createOrUpdate(Collection collection) {
        try {
            var collectionType = typeService.getTypeForCode(collection.getCode());
            LOG.info("A collection with code '{}' already exists, ignoring creation...", collection.getCode());
            return (CollectionTypeModel) collectionType;
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing collection found with code '{}', creating new ...", collection.getCode());
            CollectionTypeModel collectionType = modelService.create(CollectionTypeModel.class);
            collectionType.setCode(collection.getCode());
            if (CollectionUtils.isNotEmpty(collection.getName())) {
                collection.getName().forEach(config -> {
                    collectionType.setName(config.getValue(),
                            commonI18NService.getLocaleForIsoCode(config.getLang()));
                    collectionType.setDescription(config.getValue(),
                            commonI18NService.getLocaleForIsoCode(config.getLang()));
                });
            }

            collectionType.setElementType(typeService.getTypeForCode(collection.getElementType()));

            collectionType.setTypeOfCollection(TypeOfCollectionEnum.valueOf(collection.getTypeOfCollection().toUpperCase()));
            collectionType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            collectionType.setAutocreate(true);
            collectionType.setGenerate(false);

            modelService.save(collectionType);
            LOG.info("Collection '{}'  created...", collection.getCode());
            return collectionType;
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

}

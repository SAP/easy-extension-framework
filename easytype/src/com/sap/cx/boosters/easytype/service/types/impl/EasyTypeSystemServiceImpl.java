/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.map.data.MapType;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Objects;

/**
 * The type Easy type service.
 */
public class EasyTypeSystemServiceImpl implements EasyTypeSystemService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeSystemServiceImpl.class);

    private EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService;

    private EasyTypeService<Collection, CollectionTypeModel> easyCollectionService;

    private EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService;

    private EasyTypeService<MapType, MapTypeModel> easyMapTypeService;

    private EasyTypeService<Relation, RelationMetaTypeModel> easyRelationsService;


    @Override
    public void createOrUpdateEasyTypes(Path easyTypesJSONPath) {


        try {
            EasyTypeDefinition definition = getDefinition(easyTypesJSONPath);

            Objects.requireNonNullElse(definition.getEnumtypes(), Collections.<EnumType>emptySet()).forEach(easyEnumService::createOrUpdate);
            Objects.requireNonNullElse(definition.getCollectiontypes(), Collections.<Collection>emptySet()).forEach(easyCollectionService::createOrUpdate);
            Objects.requireNonNullElse(definition.getMaptypes(), Collections.<MapType>emptySet()).forEach(easyMapTypeService::createOrUpdate);
            Objects.requireNonNullElse(definition.getItemtypes(), Collections.<ItemType>emptySet()).forEach(easyItemTypeService::createOrUpdate);
            Objects.requireNonNullElse(definition.getRelations(), Collections.<Relation>emptySet()).forEach(easyRelationsService::createOrUpdate);
        } catch (IOException e) {
            throw new EasySystemException("Error occurred while processing easy types.", e);
        }
    }

    @Override
    public EasyTypeDefinition getDefinition(Path pathToEasyTypesConfig) throws IOException {
        LOG.debug("Serializing the easy type definitions ...");
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(pathToEasyTypesConfig.toFile(), EasyTypeDefinition.class);
    }

    public void setEasyEnumService(EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService) {
        this.easyEnumService = easyEnumService;
    }

    public void setEasyCollectionService(EasyTypeService<Collection, CollectionTypeModel> easyCollectionService) {
        this.easyCollectionService = easyCollectionService;
    }

    public void setEasyItemTypeService(EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService) {
        this.easyItemTypeService = easyItemTypeService;
    }

    public void setEasyMapTypeService(EasyTypeService<MapType, MapTypeModel> easyMapTypeService) {
        this.easyMapTypeService = easyMapTypeService;
    }

    public void setEasyRelationsService(EasyTypeService<Relation, RelationMetaTypeModel> easyRelationsService) {
        this.easyRelationsService = easyRelationsService;
    }
}

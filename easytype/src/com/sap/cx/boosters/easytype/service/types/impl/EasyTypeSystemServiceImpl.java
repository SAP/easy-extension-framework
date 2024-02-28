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

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.EASY_TYPE_JSON_FILENAME;

/**
 * The type Easy type service.
 */
public class EasyTypeSystemServiceImpl implements EasyTypeSystemService {

    private EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService;

    private EasyTypeService<Collection, CollectionTypeModel> easyCollectionService;

    private EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService;

    private EasyTypeService<MapType, MapTypeModel> easyMapTypeService;

    private EasyTypeService<Relation, RelationMetaTypeModel> easyRelationsService;


    @Override
    public void createOrUpdateEasyTypes(String extensionDirectory) {

        final var easyTypesJSONPath = Paths.get(extensionDirectory, "src/main/resources", EASY_TYPE_JSON_FILENAME);


        try {
            EasyTypeDefinition definition = getDefinition(easyTypesJSONPath);

            definition.getEnumtypes().forEach(easyEnumService::createOrUpdate);
            definition.getCollectiontypes().forEach(easyCollectionService::createOrUpdate);
            definition.getMaptypes().forEach(easyMapTypeService::createOrUpdate);
            definition.getItemtypes().forEach(easyItemTypeService::createOrUpdate);
            definition.getRelations().forEach(easyRelationsService::createOrUpdate);
        } catch (IOException e) {
            throw new EasySystemException("Error occurred while processing easy types.", e);
        }
    }

    @Override
    public EasyTypeDefinition getDefinition(Path pathToEasyTypesConfig) throws IOException{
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

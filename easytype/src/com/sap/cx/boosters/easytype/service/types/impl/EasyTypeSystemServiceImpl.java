/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.map.data.MapType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The type Easy type service.
 */
public class EasyTypeSystemServiceImpl implements EasyTypeSystemService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeSystemServiceImpl.class);

    private static final String ENUM_TYPES = "enumtypes";

    private static final String COLLECTION_TYPES = "collectiontypes";

    private static final String MAP_TYPES = "maptypes";

    private static final String ITEM_TYPES = "itemtypes";

    private static final String RELATIONS = "relations";

    private EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService;

    private EasyTypeService<Collection, CollectionTypeModel> easyCollectionService;

    private EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService;

    private EasyTypeService<MapType, MapTypeModel> easyMapTypeService;

    private EasyTypeService<Relation, RelationMetaTypeModel> easyRelationsService;


    @Override
    public void createOrUpdateEasyTypes(String itemDefinitionsLocation) {
        JSONParser jsonParser = new JSONParser();
        try (var reader = new FileReader(itemDefinitionsLocation)) {
            JSONObject definitions = (JSONObject) jsonParser.parse(reader);
            this.<EnumType>parseTypes(definitions, ENUM_TYPES, EnumType.class).forEach(easyEnumService::createOrUpdate);
            this.<Collection>parseTypes(definitions, COLLECTION_TYPES, Collection.class).forEach(easyCollectionService::createOrUpdate);
            this.<MapType>parseTypes(definitions, MAP_TYPES, MapType.class).forEach(easyMapTypeService::createOrUpdate);
            this.<ItemType>parseTypes(definitions, ITEM_TYPES, ItemType.class).forEach(easyItemTypeService::createOrUpdate);
            this.<Relation>parseTypes(definitions, RELATIONS, Relation.class).forEach(easyRelationsService::createOrUpdate);
        } catch (IOException | ParseException e) {
            LOG.error("Error occurred", e);
        }
    }

    private <T> List<T> parseTypes(JSONObject definition, String definitionType, Class<?> definitionClass) {
        if (definition.containsKey(definitionType)) {
            JSONArray easyItemTypes = (JSONArray) definition.get(definitionType);
            if (!easyItemTypes.isEmpty()) {
                ObjectMapper mapper = new ObjectMapper();
                try {
                    return mapper.readValue(easyItemTypes.toJSONString(), mapper.getTypeFactory().constructParametricType(ArrayList.class, definitionClass));
                } catch (JsonProcessingException exception) {
                    throw new EasySystemException(String.format("Failed to parse [%s] from easytype.json ", definitionType), exception);
                }
            }
        }
        return Collections.emptyList();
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

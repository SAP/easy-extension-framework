/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types.impl;

import com.sap.cx.boosters.easytype.service.EasyTypeService;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import org.apache.commons.collections.CollectionUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.IOException;

/**
 * The type Easy type service.
 */
public class EasyTypeSystemServiceImpl implements EasyTypeSystemService {
    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeSystemServiceImpl.class);

    private EasyTypeService easyEnumService;

    private EasyTypeService easyCollectionService;

    private EasyTypeService easyItemTypeService;

    private EasyTypeService easyMapTypeService;

    private EasyTypeService easyRelationsService;


    @Override
    public void createOrUpdateEasyTypes(String itemDefinitionsLocation) {

        JSONObject definitions;
        JSONParser jsonParser = new JSONParser();
        try (var reader = new FileReader(itemDefinitionsLocation)) {
            definitions = (JSONObject) jsonParser.parse(reader);

            JSONArray enumTypes = (JSONArray) definitions.get("enumtypes");
            JSONArray collectionTypes = (JSONArray) definitions.get("collectiontypes");
            JSONArray mapTypes = (JSONArray) definitions.get("maptypes");
            JSONArray easyItemTypes = (JSONArray) definitions.get("itemtypes");
            JSONArray relations = (JSONArray) definitions.get("relations");

            if (CollectionUtils.isNotEmpty(enumTypes)) {
                enumTypes.forEach(easyEnumService::createOrUpdate);
            }
            if (CollectionUtils.isNotEmpty(collectionTypes)) {
                collectionTypes.forEach(easyCollectionService::createOrUpdate);
            }
            if (CollectionUtils.isNotEmpty(mapTypes)) {
                mapTypes.forEach(easyMapTypeService::createOrUpdate);
            }
            if (CollectionUtils.isNotEmpty(easyItemTypes)) {
                easyItemTypes.forEach(easyItemTypeService::createOrUpdate);
            }
            if (CollectionUtils.isNotEmpty(relations)) {
                relations.forEach(easyRelationsService::createOrUpdate);
            }

        } catch (IOException | ParseException e) {
            LOG.error("Error occurred", e);
        }

    }

    /**
     * Sets easy item type service.
     *
     * @param easyItemTypeService the easy item type service
     */
    public void setEasyItemTypeService(EasyTypeService easyItemTypeService) {
        this.easyItemTypeService = easyItemTypeService;
    }

    /**
     * Sets easy enum service.
     *
     * @param easyEnumService the easy enum service
     */
    public void setEasyEnumService(EasyTypeService easyEnumService) {
        this.easyEnumService = easyEnumService;
    }

    /**
     * Sets easy collection service.
     *
     * @param easyCollectionService the easy collection service
     */
    public void setEasyCollectionService(EasyTypeService easyCollectionService) {
        this.easyCollectionService = easyCollectionService;
    }

    public void setEasyMapTypeService(EasyTypeService easyMapTypeService) {
        this.easyMapTypeService = easyMapTypeService;
    }

    public void setEasyRelationsService(EasyTypeService easyRelationsService) {
        this.easyRelationsService = easyRelationsService;
    }
}

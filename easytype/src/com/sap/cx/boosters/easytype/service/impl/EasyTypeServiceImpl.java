/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.impl;

import com.sap.cx.boosters.easytype.collection.service.EasyCollectionService;
import com.sap.cx.boosters.easytype.enumeration.service.EasyEnumService;
import com.sap.cx.boosters.easytype.itemtype.service.EasyItemTypeService;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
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
public class EasyTypeServiceImpl implements EasyTypeService {
    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeServiceImpl.class);

    private EasyEnumService easyEnumService;

    private EasyCollectionService easyCollectionService;

    private EasyItemTypeService easyItemTypeService;

    @Override
    public void createOrUpdateEasyTypes(String itemDefinitionsLocation) {

        JSONObject definitions;
        JSONParser jsonParser = new JSONParser();
        try (var reader = new FileReader(itemDefinitionsLocation)) {
            definitions = (JSONObject) jsonParser.parse(reader);

            JSONArray enumTypes = (JSONArray) definitions.get("enumtypes");
            JSONArray collectionTypes = (JSONArray) definitions.get("collectiontypes");
            JSONArray easyItemTypes = (JSONArray) definitions.get("itemtypes");

            if(CollectionUtils.isNotEmpty(enumTypes)) {
                enumTypes.forEach(easyEnumService::createOrUpdate);
            }
            if(CollectionUtils.isNotEmpty(collectionTypes)) {
                collectionTypes.forEach(easyCollectionService::createOrUpdate);
            }
            if(CollectionUtils.isNotEmpty(easyItemTypes)) {
                easyItemTypes.forEach(easyItemTypeService::createOrUpdate);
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
    public void setEasyItemTypeService(EasyItemTypeService easyItemTypeService) {
        this.easyItemTypeService = easyItemTypeService;
    }

    /**
     * Sets easy enum service.
     *
     * @param easyEnumService the easy enum service
     */
    public void setEasyEnumService(EasyEnumService easyEnumService) {
        this.easyEnumService = easyEnumService;
    }

    /**
     * Sets easy collection service.
     *
     * @param easyCollectionService the easy collection service
     */
    public void setEasyCollectionService(EasyCollectionService easyCollectionService) {
        this.easyCollectionService = easyCollectionService;
    }
}

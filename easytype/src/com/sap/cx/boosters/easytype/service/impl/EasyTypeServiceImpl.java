/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.impl;

import com.sap.cx.boosters.easytype.collection.service.EasyCollectionService;
import com.sap.cx.boosters.easytype.enumeration.service.EasyEnumService;
import com.sap.cx.boosters.easytype.itemtype.service.EasyItemTypeService;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.IOException;

public class EasyTypeServiceImpl implements EasyTypeService {
    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeServiceImpl.class);

    private EasyEnumService easyEnumService;

    private EasyCollectionService easyCollectionService;

    private EasyItemTypeService easyItemTypeService;

    @Override
    public void createOrUpdateEasyTypes(String itemDefinitionsLocation) {

        JSONObject definitions = new JSONObject();
        JSONParser jsonParser = new JSONParser();
        try (var reader = new FileReader(itemDefinitionsLocation)) {
            definitions = (JSONObject) jsonParser.parse(reader);

            JSONArray enumTypes = (JSONArray) definitions.get("enumtypes");
            JSONArray collectionTypes = (JSONArray) definitions.get("collectiontypes");
            JSONArray easyItemTypes = (JSONArray) definitions.get("itemtypes");

            enumTypes.forEach(easyEnumService::createEnumType);
            collectionTypes.forEach(easyCollectionService::createCollectionType);
            easyItemTypes.forEach(easyItemTypeService::createItemType);

        } catch (IOException | ParseException e) {
            LOG.error("Error occurred", e);
        }

    }

    public void setEasyItemTypeService(EasyItemTypeService easyItemTypeService) {
        this.easyItemTypeService = easyItemTypeService;
    }

    public void setEasyEnumService(EasyEnumService easyEnumService) {
        this.easyEnumService = easyEnumService;
    }

    public void setEasyCollectionService(EasyCollectionService easyCollectionService) {
        this.easyCollectionService = easyCollectionService;
    }
}

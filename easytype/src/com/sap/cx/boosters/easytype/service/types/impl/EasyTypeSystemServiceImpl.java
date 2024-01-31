/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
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
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * The type Easy type service.
 */
public class EasyTypeSystemServiceImpl implements EasyTypeSystemService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeSystemServiceImpl.class);

    public static final String EASY_TYPE_JSON_FILENAME = "easytypes.json";

    private EasyTypeService easyEnumService;

    private EasyTypeService easyCollectionService;

    private EasyTypeService easyItemTypeService;

    private EasyTypeService easyMapTypeService;

    private EasyTypeService easyRelationsService;


    @Override
    public void createOrUpdateEasyTypes(String extensionDirectory) {

        final var easyTypesJSONPath = Paths.get(extensionDirectory, "src/main/resources", EASY_TYPE_JSON_FILENAME);

        JSONObject definitions;
        JSONParser jsonParser = new JSONParser();

        if (Files.exists(easyTypesJSONPath)) {

            try (var reader = new FileReader(easyTypesJSONPath.toFile())) {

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
                // LOG.error(e.getMessage(), e);
                throw new EasyExtensionTaskProcessingException(e.getMessage(),e);
            }

        } else {
             // LOG.info("No easy type configured for easy extension '{}' and repository '{}'. Skipping..", extension.getId(), repository.getCode());
             // getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("No easy type configured for easy extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
        }

        // TODO load types definitions from annotated classes

        final var modelsDir = Paths.get(extensionDirectory, "gensrc/main/groovy");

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

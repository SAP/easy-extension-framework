/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.itemtype.service.impl;

import com.sap.cx.boosters.easytype.itemtype.service.EasyItemTypeService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

import javax.annotation.Resource;
import java.io.FileReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/**
 * The type Easy item type service impl test.
 */
@IntegrationTest
public class EasyItemTypeServiceImplTest extends ServicelayerBaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImplTest.class);

    @Resource
    private EasyItemTypeService easyItemTypeService;

    /**
     * Test create deployment.
     */
    @Test
    public void testCreateDeployment() {
        JSONObject easyTypeJSON;
        JSONParser jsonParser = new JSONParser();
        String location = "/easytype/metadata/easytype.json";
        try (var reader = new ClasspathResourceLoader().getResourceReader(location, "UTF-8")) {
            easyTypeJSON = (JSONObject) jsonParser.parse(reader);
            JSONArray easyItemTypes = (JSONArray) easyTypeJSON.get("itemtypes");
           String yDeploymentSQL = easyItemTypeService.prepareYDeploymentSQL((JSONObject) easyItemTypes.get(0));
           assertNotNull(yDeploymentSQL);
        } catch (IOException | ParseException e) {
            LOG.error("Error occurred", e);
        }
    }
}
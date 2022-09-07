/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.data;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easycore.data.EasyEventData;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

import static org.junit.Assert.assertNotNull;

@UnitTest
public class EasyEventDataUnitTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEventDataUnitTest.class);

    @Test
    public void testEventDataToJSON() throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        EasyEventData eventData = new EasyEventData();
        eventData.setBranch("master");
        eventData.setCommit("a7s87ba79a");
        eventData.setMessage("Deployment completed.");
        eventData.setClusterGroups(Arrays.asList("accStorefront"));
        eventData.setClusterId(1);
        eventData.setStatus("SUCCESS");
        String eventDataJSON = mapper.writeValueAsString(eventData);
        assertNotNull(eventDataJSON);
        LOG.info("Converted JSON is: {}", eventDataJSON);
    }

}

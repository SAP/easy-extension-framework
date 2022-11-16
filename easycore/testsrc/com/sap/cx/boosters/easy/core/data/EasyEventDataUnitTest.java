/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.data;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.StdDateFormat;
import com.sap.cx.boosters.easycore.data.EasyEventData;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertNotNull;

@UnitTest
public class EasyEventDataUnitTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEventDataUnitTest.class);

    private ObjectMapper mapper;

    @Before
    public void setUp(){
        mapper = new ObjectMapper();
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.setDateFormat(new StdDateFormat().withColonInTimeZone(true));
    }
    @Test
    public void testEventDataToJSON() throws JsonProcessingException {
        EasyEventData eventData = new EasyEventData();
        eventData.setMessage("Deployment completed.");
        eventData.setExtensionName("Hello World");
        eventData.setStart(Calendar.getInstance().getTime());
        eventData.setEnd(Calendar.getInstance().getTime());
        eventData.setStatus("SUCCESS");
        String eventDataJSON = mapper.writeValueAsString(eventData);
        assertNotNull(eventDataJSON);
        LOG.info("Converted JSON is: {}", eventDataJSON);
    }

    @Test
    public void testJSONToEventData() throws JsonProcessingException{
        EasyEventData eventData = new EasyEventData();
        eventData.setMessage("Deployment completed.");
        eventData.setExtensionName("Hello World");
        eventData.setStart(Calendar.getInstance().getTime());
        eventData.setEnd(Calendar.getInstance().getTime());
        eventData.setStatus("SUCCESS");
        String eventDataJSON = mapper.writeValueAsString(List.of(eventData));
        List<EasyEventData> events = mapper.readValue(eventDataJSON, mapper.getTypeFactory().constructCollectionType(List.class, EasyEventData.class));
        assertNotNull(events);
        LOG.info("Events: {}", events);

    }

}

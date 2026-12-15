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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@UnitTest
class EasyEventDataUnitTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEventDataUnitTest.class);

    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.setDateFormat(new StdDateFormat().withColonInTimeZone(true));
    }

    // -----------------------------------------------------------------------
    // Full-object serialization / deserialization (composite scenarios)
    // -----------------------------------------------------------------------

    @Test
    void testEventDataToJSON() throws JsonProcessingException {
        EasyEventData eventData = buildFullEventData();
        String eventDataJSON = mapper.writeValueAsString(eventData);
        assertNotNull(eventDataJSON);
        LOG.info("Converted JSON is: {}", eventDataJSON);
    }

    @Test
    void testJSONToEventData() throws JsonProcessingException {
        EasyEventData eventData = buildFullEventData();
        String eventDataJSON = mapper.writeValueAsString(List.of(eventData));
        List<EasyEventData> events = mapper.readValue(
                eventDataJSON,
                mapper.getTypeFactory().constructCollectionType(List.class, EasyEventData.class));
        assertNotNull(events);
        LOG.info("Events: {}", events);
    }

    // -----------------------------------------------------------------------
    // Parameterized: each string field appears as its JSON key after serialization
    // -----------------------------------------------------------------------

    static Stream<Arguments> stringFieldCases() {
        return Stream.of(
                arguments("status",        (BiConsumer<EasyEventData, String>) EasyEventData::setStatus,        "\"status\""),
                arguments("extensionName", (BiConsumer<EasyEventData, String>) EasyEventData::setExtensionName, "\"extensionName\""),
                arguments("message",       (BiConsumer<EasyEventData, String>) EasyEventData::setMessage,       "\"message\"")
        );
    }

    @ParameterizedTest(name = "field {0} serializes with JSON key {2}")
    @MethodSource("stringFieldCases")
    void serialize_stringField_appearsInJson(
            String fieldName,
            BiConsumer<EasyEventData, String> setter,
            String expectedJsonKey) throws JsonProcessingException {

        EasyEventData event = new EasyEventData();
        setter.accept(event, "testValue");

        String json = mapper.writeValueAsString(event);

        assertTrue(json.contains(expectedJsonKey),
                () -> "Expected JSON to contain key " + expectedJsonKey + " but was: " + json);
        assertTrue(json.contains("testValue"),
                () -> "Expected JSON to contain value 'testValue' but was: " + json);
    }

    // -----------------------------------------------------------------------
    // Parameterized: round-trip preserves each string field value
    // -----------------------------------------------------------------------

    static Stream<Arguments> roundTripStringFieldCases() {
        return Stream.of(
                arguments("status",        (BiConsumer<EasyEventData, String>) EasyEventData::setStatus,        (Function<EasyEventData, String>) EasyEventData::getStatus),
                arguments("extensionName", (BiConsumer<EasyEventData, String>) EasyEventData::setExtensionName, (Function<EasyEventData, String>) EasyEventData::getExtensionName),
                arguments("message",       (BiConsumer<EasyEventData, String>) EasyEventData::setMessage,       (Function<EasyEventData, String>) EasyEventData::getMessage)
        );
    }

    @ParameterizedTest(name = "round-trip preserves field {0}")
    @MethodSource("roundTripStringFieldCases")
    void roundTrip_stringField_preservesValue(
            String fieldName,
            BiConsumer<EasyEventData, String> setter,
            Function<EasyEventData, String> getter) throws JsonProcessingException {

        final String expected = "roundTripValue_" + fieldName;
        EasyEventData original = new EasyEventData();
        setter.accept(original, expected);

        String json = mapper.writeValueAsString(original);
        EasyEventData restored = mapper.readValue(json, EasyEventData.class);

        assertEquals(expected, getter.apply(restored),
                () -> "Round-trip must preserve value of field: " + fieldName);
    }

    // -----------------------------------------------------------------------
    // Parameterized: date fields (start / end) survive round-trip
    // -----------------------------------------------------------------------

    static Stream<Arguments> dateFieldCases() {
        return Stream.of(
                arguments("start", (BiConsumer<EasyEventData, Date>) EasyEventData::setStart, (Function<EasyEventData, Date>) EasyEventData::getStart),
                arguments("end",   (BiConsumer<EasyEventData, Date>) EasyEventData::setEnd,   (Function<EasyEventData, Date>) EasyEventData::getEnd)
        );
    }

    @ParameterizedTest(name = "round-trip preserves date field {0}")
    @MethodSource("dateFieldCases")
    void roundTrip_dateField_preservesValue(
            String fieldName,
            BiConsumer<EasyEventData, Date> setter,
            Function<EasyEventData, Date> getter) throws JsonProcessingException {

        final Date expected = Calendar.getInstance().getTime();
        // truncate to millisecond precision (JSON date format keeps ms)
        final Date truncated = new Date(expected.getTime() / 1000 * 1000);
        EasyEventData original = new EasyEventData();
        setter.accept(original, truncated);

        String json = mapper.writeValueAsString(original);
        EasyEventData restored = mapper.readValue(json, EasyEventData.class);

        assertEquals(truncated, getter.apply(restored),
                () -> "Round-trip must preserve value of date field: " + fieldName);
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private EasyEventData buildFullEventData() {
        EasyEventData eventData = new EasyEventData();
        eventData.setMessage("Deployment completed.");
        eventData.setExtensionName("Hello World");
        eventData.setStart(Calendar.getInstance().getTime());
        eventData.setEnd(Calendar.getInstance().getTime());
        eventData.setStatus("SUCCESS");
        return eventData;
    }
}

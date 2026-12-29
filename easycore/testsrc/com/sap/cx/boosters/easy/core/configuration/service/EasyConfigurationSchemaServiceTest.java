/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import com.sap.cx.boosters.easy.core.configuration.service.impl.DefaultEasyConfigurationSchemaService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the placeholders in the configuration schema of an installation wizard.
 */
@UnitTest
@DisplayName("EasyConfigurationSchemaService Tests")
class EasyConfigurationSchemaServiceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private EasyConfigurationSchemaProvider provider;
    private DefaultEasyConfigurationSchemaService service;

    @BeforeEach
    void setUp() {
        provider = mock(EasyConfigurationSchemaProvider.class);
        when(provider.getVariables()).thenReturn(Map.of(
                "websiteUids", "\"electronics\",\"apparel\"",
                "oneSite", "\"electronics\"",
                "noSite", "",
                "shopName", "My $1 \\ \"shop\"",
                "tricky", "\"${websiteUids}\""));
        service = new DefaultEasyConfigurationSchemaService();
        service.setEasyConfigurationSchemaProviders(List.of(provider));
    }

    private Map<String, Object> resolve(final String schema) throws JsonProcessingException {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(schema).when(extension).getConfigurationSchema();
        return service.getResolvedSchema(extension);
    }

    static Stream<Arguments> placeholders() {
        return Stream.of(
                Arguments.of("a list gets all values", "{\"enum\":[\"${websiteUids}\"]}", "{\"enum\":[\"electronics\",\"apparel\"]}"),
                Arguments.of("other values of the list stay", "{\"enum\":[\"all\",\"${websiteUids}\"]}", "{\"enum\":[\"all\",\"electronics\",\"apparel\"]}"),
                Arguments.of("no values", "{\"enum\":[\"${noSite}\"]}", "{\"enum\":[]}"),
                Arguments.of("nested", "{\"a\":{\"b\":[{\"enum\":[\"${oneSite}\"]}]}}", "{\"a\":{\"b\":[{\"enum\":[\"electronics\"]}]}}"),
                Arguments.of("one value outside a list", "{\"default\":\"${oneSite}\"}", "{\"default\":\"electronics\"}"),
                Arguments.of("in the middle of a text", "{\"title\":\"Shop: ${shopName}!\"}", "{\"title\":\"Shop: My $1 \\\\ \\\"shop\\\"!\"}"),
                Arguments.of("a value is not replaced again", "{\"enum\":[\"${tricky}\"]}", "{\"enum\":[\"${websiteUids}\"]}"),
                Arguments.of("next to a pattern", "{\"enum\":[\"${oneSite}\"],\"pattern\":\"^\\\\d+$\"}", "{\"enum\":[\"electronics\"],\"pattern\":\"^\\\\d+$\"}"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("placeholders")
    @DisplayName("known placeholders are replaced")
    void replacesKnownPlaceholders(final String description, final String schema, final String expected) throws JsonProcessingException {
        assertEquals(MAPPER.readValue(expected, Map.class), resolve(schema));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "{\"pattern\":\"^https?://[^/\\\\s]+$\"}",
            "{\"enum\":[\"${unknown}\"]}",
            "{\"title\":\"${1 + 1}\"}",
            "{\"title\":\"$websiteUids\"}",
            "{\"title\":\"<%= 1 + 1 %><% out << 2 %>\"}",
            "{\"type\":\"object\",\"minimum\":1,\"x\":null,\"y\":true}"})
    @DisplayName("everything else stays as it is and is never evaluated")
    void keepsEverythingElse(final String schema) throws JsonProcessingException {
        assertEquals(MAPPER.readValue(schema, Map.class), resolve(schema));
    }

    @Test
    @DisplayName("the providers are not asked for a schema without placeholders")
    void doesNotAskProvidersWithoutNeed() throws JsonProcessingException {
        resolve("{\"type\":\"object\"}");

        verify(provider, never()).getVariables();
    }

    @Test
    @DisplayName("no schema, and a schema that is not JSON")
    void emptyOrBroken() throws JsonProcessingException {
        assertNull(resolve(null));
        assertNull(resolve(""));
        assertThrows(JsonProcessingException.class, () -> resolve("{broken"));
    }
}

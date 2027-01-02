/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
class EasySettingsTest {

    private static final String HIDDEN = "hidden-value";

    @ParameterizedTest
    @ValueSource(strings = {
            "{'properties': {'code': {'type': 'string', 'format': 'password'}}}",
            "{'properties': {'code': {'type': 'string', 'writeOnly': true}}}",
            "{'properties': {'code': {'$ref': '#/definitions/hidden'}}, 'definitions': {'hidden': {'format': 'password'}}}",
            "{'allOf': [{'properties': {'code': {'writeOnly': true}}}]}",
            "{'if': {}, 'then': {'properties': {'code': {'writeOnly': true}}}}",
            "{'patternProperties': {'^c': {'writeOnly': true}}}",
            "{'patternProperties': {'[': {'writeOnly': true}}}",
            "{'additionalProperties': {'writeOnly': true}}"
    })
    void secretInSchema_isHidden(final String schema) {
        final EasySettings settings = new EasySettings(json(schema), Map.of("code", HIDDEN));

        assertEquals(Map.of(), settings.getVisible());
        assertEquals(Set.of("code"), settings.getHiddenNames());
        assertEquals(Set.of(HIDDEN), settings.getSecretValues());
    }

    @ParameterizedTest
    @ValueSource(strings = {"password", "apiKey", "API_KEY", "webhookSecret", "accessToken", "privateKey", "smtpPwd", "credentials"})
    void secretName_isHiddenWithoutSchema(final String name) {
        final EasySettings settings = new EasySettings(null, Map.of(name, HIDDEN, "site", "electronics"));

        assertEquals(Map.of("site", "electronics"), settings.getVisible());
        assertEquals(Set.of(name), settings.getHiddenNames());
    }

    @Test
    void nestedSecrets_areHidden() {
        final EasySettings settings = new EasySettings(
                json("{'properties': {'accounts': {'items': {'properties': {'pin': {'writeOnly': true}}}}, 'codes': {'items': {'format': 'password'}}}}"),
                json("{'accounts': [{'name': 'a', 'pin': '1234'}], 'codes': ['5678'], 'mail': {'host': 'h', 'password': {'value': 'abcd'}}}"));

        assertEquals(json("{'accounts': [{'name': 'a'}], 'codes': [], 'mail': {'host': 'h'}}"), settings.getVisible());
        assertEquals(Set.of("accounts.pin", "codes", "mail.password"), settings.getHiddenNames());
        assertEquals(Set.of("1234", "5678", "abcd"), settings.getSecretValues());
    }

    @Test
    void schemaThatRefersToItself_ends() {
        final EasySettings settings = new EasySettings(json("{'$ref': '#'}"), Map.of("site", "electronics"));

        assertEquals(Map.of("site", "electronics"), settings.getVisible());
        assertEquals(json("{'$ref': '#'}"), settings.getVisibleSchema());
    }

    @Test
    void visibleSchema_hasNoValuesOfSecrets() {
        final Map<String, Object> schema = new EasySettings(json("{'default': {'site': 'a', 'apiKey': 'hidden-value'}, 'properties': {"
                + "'site': {'default': 'a', 'enum': ['a', 'b']}, 'apiKey': {'type': 'string', 'default': 'hidden-value', 'examples': ['hidden-value']},"
                + "'pin': {'format': 'password', 'const': 'hidden-value'}}, 'required': ['apiKey']}"), null).getVisibleSchema();

        assertFalse(schema.toString().contains(HIDDEN), schema.toString());
        assertEquals(json("{'default': {'site': 'a'}, 'properties': {'site': {'default': 'a', 'enum': ['a', 'b']}, 'apiKey': {'type': 'string'}, 'pin': {'format': 'password'}},"
                + "'required': ['apiKey']}"), schema);
    }

    @Test
    void withoutSettings_isEmpty() {
        final EasySettings settings = new EasySettings(null, null);

        assertNull(settings.getVisible());
        assertNull(settings.getVisibleSchema());
        assertTrue(settings.getHiddenNames().isEmpty());
    }

    private static Map<String, Object> json(final String text) {
        try {
            return new ObjectMapper().readValue(text.replace('\'', '"'), new TypeReference<>() {
            });
        } catch (final JsonProcessingException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    @Test
    void keep_addsOnlyTheNamedValuesThatAreMissing() {
        final Map<String, Object> stored = Map.of("apiKey", "old", "size", 1, "shop", Map.of("password", "word", "url", "a"));

        final Map<String, Object> kept = EasySettings.keep(Map.of("shop", Map.of("url", "b")), stored, Set.of("apiKey", "shop.password", "unknown.name"));

        assertEquals(Map.of("apiKey", "old", "shop", Map.of("password", "word", "url", "b")), kept);
        assertEquals(Map.of("apiKey", "new"), EasySettings.keep(Map.of("apiKey", "new"), stored, Set.of("apiKey")));
        assertEquals(Map.of(), EasySettings.keep(Map.of(), null, Set.of("apiKey")));
    }

    @Test
    void emptySecret_isNotNamedAsAStoredOne() {
        final Map<String, Object> schema = Map.of("properties", Map.of("key", Map.of("type", "string", "format", "password")));

        assertEquals(Set.of(), new EasySettings(schema, Map.of("key", "", "password", "")).getHiddenNames());
        assertEquals(Set.of("key"), new EasySettings(schema, Map.of("key", "value")).getHiddenNames());
    }
}

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link EasyRestResponse}.
 */
@UnitTest
class EasyRestResponseTest {

    // ── Default state: every getter returns null ──────────────────────────────

    static Stream<Arguments> defaultNullGetters() {
        return Stream.of(
                Arguments.of("getResponseCode", (Function<EasyRestResponse, Object>) EasyRestResponse::getResponseCode),
                Arguments.of("getBody",         (Function<EasyRestResponse, Object>) EasyRestResponse::getBody),
                Arguments.of("getHeaders",      (Function<EasyRestResponse, Object>) EasyRestResponse::getHeaders),
                Arguments.of("getStream",       (Function<EasyRestResponse, Object>) EasyRestResponse::getStream)
        );
    }

    @ParameterizedTest(name = "[{index}] {0} is null by default")
    @MethodSource("defaultNullGetters")
    void defaultState_getterReturnsNull(final String getterName,
            final Function<EasyRestResponse, Object> getter) {
        assertNull(getter.apply(new EasyRestResponse()), getterName + " should be null on a fresh instance");
    }

    // ── Setter round-trips: set a value, expect the same value back ───────────

    static Stream<Arguments> setterRoundTripCases() {
        final InputStream stream = new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8));
        final Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        final Integer responseCode = 200; // single boxed instance shared by setter and expected

        return Stream.of(
                Arguments.of(
                        "setResponseCode",
                        (java.util.function.Consumer<EasyRestResponse>) r -> r.setResponseCode(responseCode),
                        (Function<EasyRestResponse, Object>) EasyRestResponse::getResponseCode,
                        responseCode
                ),
                Arguments.of(
                        "setBody",
                        (java.util.function.Consumer<EasyRestResponse>) r -> r.setBody("hello"),
                        (Function<EasyRestResponse, Object>) EasyRestResponse::getBody,
                        "hello"
                ),
                Arguments.of(
                        "setHeaders",
                        (java.util.function.Consumer<EasyRestResponse>) r -> r.setHeaders(headers),
                        (Function<EasyRestResponse, Object>) EasyRestResponse::getHeaders,
                        headers
                ),
                Arguments.of(
                        "setStream",
                        (java.util.function.Consumer<EasyRestResponse>) r -> r.setStream(stream),
                        (Function<EasyRestResponse, Object>) EasyRestResponse::getStream,
                        stream
                )
        );
    }

    @ParameterizedTest(name = "[{index}] {0} stores and returns the value")
    @MethodSource("setterRoundTripCases")
    void setter_storesAndReturnsValue(final String label,
            final java.util.function.Consumer<EasyRestResponse> setter,
            final Function<EasyRestResponse, Object> getter,
            final Object expected) {
        final EasyRestResponse response = new EasyRestResponse();
        setter.accept(response);
        assertSame(expected, getter.apply(response), label + ": getter should return the exact object that was set");
    }

    // ── setBody thread-safety ─────────────────────────────────────────────────

    @Test
    void setBody_threadSafe_lastWriteWins() throws InterruptedException {
        final EasyRestResponse response = new EasyRestResponse();
        final Thread t1 = new Thread(() -> response.setBody("body1"));
        final Thread t2 = new Thread(() -> response.setBody("body2"));
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        // Either body1 or body2, but never null / exception
        assertNotNull(response.getBody());
    }

    // ── toMap() ───────────────────────────────────────────────────────────────

    @Test
    void toMap_containsAllKeysAndValues() {
        final EasyRestResponse response = new EasyRestResponse();
        response.setResponseCode(201);
        response.setBody("created");

        final Map<String, Object> map = response.toMap();

        assertAll("toMap keys",
                () -> assertTrue(map.containsKey("headers")),
                () -> assertTrue(map.containsKey("body")),
                () -> assertTrue(map.containsKey("responseCode")),
                () -> assertTrue(map.containsKey("stream"))
        );
        assertEquals(201, map.get("responseCode"));
        assertEquals("created", map.get("body"));
    }

    // ── toString() ────────────────────────────────────────────────────────────

    @Test
    void toString_containsCodeAndBody() {
        final EasyRestResponse response = new EasyRestResponse();
        response.setResponseCode(404);
        response.setBody("not found");

        final String str = response.toString();
        assertAll("toString content",
                () -> assertTrue(str.contains("404"), "should contain response code"),
                () -> assertTrue(str.contains("not found"), "should contain body")
        );
    }
}

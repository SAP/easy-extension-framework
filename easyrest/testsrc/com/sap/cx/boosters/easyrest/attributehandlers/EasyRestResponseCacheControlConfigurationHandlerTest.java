/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.enums.CacheControl;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link EasyRestResponseCacheControlConfigurationHandler}.
 */
@UnitTest
class EasyRestResponseCacheControlConfigurationHandlerTest {

    private EasyRestResponseCacheControlConfigurationHandler handler;
    private EasyRestModel model;

    @BeforeEach
    void setUp() {
        handler = new EasyRestResponseCacheControlConfigurationHandler();
        model = new EasyRestModel();
    }

    // ── get(): cacheControl + maxAge → header string ──────────────────────────
    // Covers every branch of the handler including the null-cacheControl guard
    // and the max-age conditional for PRIVATE / PUBLIC.
    // get_neverReturnsNull is subsumed: every case here has a non-null expected value.

    static Stream<Arguments> cacheControlCases() {
        return Stream.of(
                // null cacheControl always falls back to "no-cache"
                Arguments.of(null,               null, "no-cache"),
                // NO_CACHE (default branch)
                Arguments.of(CacheControl.NO_CACHE,  null, "no-cache"),
                // NO_STORE
                Arguments.of(CacheControl.NO_STORE,  null, "no-store"),
                // PRIVATE – no max-age
                Arguments.of(CacheControl.PRIVATE,   null, "private"),
                Arguments.of(CacheControl.PRIVATE,   0,    "private"),
                // PRIVATE – positive max-age
                Arguments.of(CacheControl.PRIVATE,   300,  "private, max-age=300"),
                // PUBLIC – no max-age
                Arguments.of(CacheControl.PUBLIC,    null, "public"),
                Arguments.of(CacheControl.PUBLIC,    0,    "public"),
                // PUBLIC – positive max-age
                Arguments.of(CacheControl.PUBLIC,    3600, "public, max-age=3600")
        );
    }

    @ParameterizedTest(name = "[{index}] cacheControl={0}, maxAge={1} → \"{2}\"")
    @MethodSource("cacheControlCases")
    void get_returnsExpectedHeaderString(final CacheControl cacheControl,
            final Integer maxAge,
            final String expected) {
        model.setCacheControl(cacheControl);
        model.setCacheControlMaxAge(maxAge);
        assertEquals(expected, handler.get(model));
    }

    // ── set(): always throws UnsupportedOperationException ───────────────────

    @Test
    void set_throwsUnsupportedOperationException() {
        assertThrows(UnsupportedOperationException.class,
                () -> handler.set(model, "no-cache"));
    }
}

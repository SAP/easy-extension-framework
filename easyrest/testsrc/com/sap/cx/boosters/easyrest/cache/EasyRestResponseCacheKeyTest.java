/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Unit tests for {@link EasyRestResponseCacheKey}.
 */
@UnitTest
class EasyRestResponseCacheKeyTest {

    // ── helpers ───────────────────────────────────────────────────────────────

    private static EasyRestContext contextWithService(final String name) {
        final EasyRestContext ctx = new EasyRestContext();
        final EasyRestModel model = new EasyRestModel();
        model.setName(name);
        ctx.setEasyRest(model);
        return ctx;
    }

    // ── getKey() / toString() ────────────────────────────────────────────────

    static Stream<Arguments> getKeyCases() {
        final EasyRestContext ctxWithParams = contextWithService("myService");
        ctxWithParams.setParameters(Map.of("foo", "bar"));

        return Stream.of(
                // null context → literal sentinel
                Arguments.of("null context",                        null,              "null-context"),
                // context with null easyRest and no parameters → empty string
                Arguments.of("empty context (no easyRest, no params)", new EasyRestContext(), ""),
                // context with service name, no parameters → "name#"
                Arguments.of("service name only",                   contextWithService("service"), "service#"),
                // context with service name and one parameter → "name#key:value#"
                Arguments.of("service name + parameter",            ctxWithParams,    "myService#foo:bar#")
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("getKeyCases")
    void getKey_returnsExpectedString(final String label,
            final EasyRestContext ctx,
            final String expectedKey) {
        final EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(ctx);
        final String result = key.getKey();
        assertNotNull(result, label + ": key must not be null");
        assertEquals(expectedKey, result, label);
    }

    // ── equals() ─────────────────────────────────────────────────────────────
    // Removed equals_sameInstance (tests JVM == short-circuit, not our code)
    // and equals_withNull (assertFalse(key.equals(null)) never calls our logic
    // because assertFalse delegates through Objects.equals).

    static Stream<Arguments> equalsCases() {
        final EasyRestContext emptyA = new EasyRestContext();
        final EasyRestContext emptyB = new EasyRestContext();

        final EasyRestContext pathA1 = new EasyRestContext();
        pathA1.setPath("pathA");
        final EasyRestContext pathA2 = new EasyRestContext();
        pathA2.setPath("pathA");

        final EasyRestContext pathB = new EasyRestContext();
        pathB.setPath("pathB");

        return Stream.of(
                Arguments.of("same empty context → equal",    emptyA,  emptyB,  true),
                Arguments.of("same path → equal",             pathA1,  pathA2,  true),
                Arguments.of("different paths → not equal",   pathA1,  pathB,   false)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("equalsCases")
    void equals_correctlyComparesKeys(final String label,
            final EasyRestContext ctx1,
            final EasyRestContext ctx2,
            final boolean expectedEqual) {
        final EasyRestResponseCacheKey key1 = new EasyRestResponseCacheKey(ctx1);
        final EasyRestResponseCacheKey key2 = new EasyRestResponseCacheKey(ctx2);
        if (expectedEqual) {
            assertEquals(key1, key2, label);
        } else {
            assertNotEquals(key1, key2, label);
        }
    }

    // ── hashCode() ───────────────────────────────────────────────────────────
    // Removed hashCode_withNullContext: it only compared the same value to
    // itself (assertEquals(h, h)) — a tautology that tests nothing.

    @Test
    void hashCode_equalObjects_haveSameHashCode() {
        final EasyRestContext ctx1 = new EasyRestContext();
        ctx1.setPath("same");
        final EasyRestContext ctx2 = new EasyRestContext();
        ctx2.setPath("same");

        assertEquals(
                new EasyRestResponseCacheKey(ctx1).hashCode(),
                new EasyRestResponseCacheKey(ctx2).hashCode()
        );
    }
}

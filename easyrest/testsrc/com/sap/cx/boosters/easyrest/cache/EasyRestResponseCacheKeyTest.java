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
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void getKey_withoutContext_isAFixedText() {
        assertEquals("null-context", new EasyRestResponseCacheKey(null, "user").getKey());
    }

    @Test
    void getKey_sameRequest_isTheSameKeyAndShowsOnlyTheService() {
        final String key = key(contextWithService("service"));

        assertEquals(key, key(contextWithService("service")));
        assertTrue(key.matches("service#[0-9a-f]{64}"), key);
    }

    @Test
    void getKey_otherUser_isAnotherKey() {
        final EasyRestContext ctx = contextWithService("service");

        assertNotEquals(new EasyRestResponseCacheKey(ctx, "first").getKey(), new EasyRestResponseCacheKey(ctx, "second").getKey());
    }

    static Stream<Arguments> differences() {
        return Stream.of(
                difference("path", ctx -> ctx.setPath("orders/1"), ctx -> ctx.setPath("orders/2")),
                difference("path parameters", ctx -> ctx.setPathParameters(Map.of("id", "1")), ctx -> ctx.setPathParameters(Map.of("id", "2"))),
                difference("first value", ctx -> ctx.setParameters(Map.of("a", "1")), ctx -> ctx.setParameters(Map.of("a", "2"))),
                difference("second value", ctx -> ctx.setParametersValues(Map.of("a", new String[]{"1", "2"})), ctx -> ctx.setParametersValues(Map.of("a", new String[]{"1", "3"}))),
                difference("separators in a value", ctx -> ctx.setParameters(Map.of("a", "1#b:2")), ctx -> ctx.setParameters(Map.of("a", "1", "b", "2"))),
                difference("body", ctx -> ctx.setBody(Map.of("a", 1)), ctx -> ctx.setBody(Map.of("a", 2))),
                difference("separators in the body", ctx -> ctx.setBody(new TreeMap<>(Map.of("a", "1, b=2"))), ctx -> ctx.setBody(new TreeMap<>(Map.of("a", "1", "b", "2")))),
                difference("language", ctx -> ctx.setRequestHeaders(Map.of("Accept-Language", "de")), ctx -> ctx.setRequestHeaders(Map.of("Accept-Language", "en"))),
                difference("credentials", ctx -> ctx.setRequestHeaders(Map.of("Authorization", "a")), ctx -> ctx.setRequestHeaders(Map.of("Authorization", "b"))));
    }

    private static Arguments difference(final String label, final Consumer<EasyRestContext> first, final Consumer<EasyRestContext> second) {
        return Arguments.of(label, first, second);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("differences")
    void getKey_otherRequest_isAnotherKey(final String label, final Consumer<EasyRestContext> first, final Consumer<EasyRestContext> second) {
        final EasyRestContext firstContext = contextWithService("service");
        first.accept(firstContext);
        final EasyRestContext secondContext = contextWithService("service");
        second.accept(secondContext);

        assertNotEquals(key(firstContext), key(secondContext), label);
    }

    @Test
    void getKey_headersThatDoNotMatter_areIgnored() {
        final EasyRestContext first = contextWithService("service");
        first.setRequestHeaders(Map.of("User-Agent", "a", "ACCEPT", "application/json"));
        final EasyRestContext second = contextWithService("service");
        second.setRequestHeaders(Map.of("User-Agent", "b", "accept", "application/json"));

        assertEquals(key(first), key(second));
    }

    private static String key(final EasyRestContext ctx) {
        return new EasyRestResponseCacheKey(ctx, "user").getKey();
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
        final EasyRestResponseCacheKey key1 = new EasyRestResponseCacheKey(ctx1, "user");
        final EasyRestResponseCacheKey key2 = new EasyRestResponseCacheKey(ctx2, "user");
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
                new EasyRestResponseCacheKey(ctx1, "user").hashCode(),
                new EasyRestResponseCacheKey(ctx2, "user").hashCode()
        );
    }
}

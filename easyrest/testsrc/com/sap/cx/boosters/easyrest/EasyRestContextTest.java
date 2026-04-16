/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link EasyRestContext}.
 */
@UnitTest
class EasyRestContextTest {

    // ── Map getters: null-safety and sorted-copy ─────────────────────────────
    //
    // Both getParameters() and getParametersValues() follow the same contract:
    //   • returns empty TreeMap when the backing field is null
    //   • returns a sorted (TreeMap) copy when the backing field is set
    // A single parameterized test covers all four cases without duplication.

    static Stream<Arguments> mapGetterCases() {
        // Case 1: getParameters() – null field → empty map
        final Function<EasyRestContext, Map<?, ?>> getParams = EasyRestContext::getParameters;
        // Case 2: getParameters() – populated field → sorted copy
        final Function<EasyRestContext, Map<?, ?>> getParamsPopulated = ctx -> {
            Map<String, String> m = new HashMap<>();
            m.put("b", "2");
            m.put("a", "1");
            ctx.setParameters(m);
            return ctx.getParameters();
        };
        // Case 3: getParametersValues() – null field → empty map
        final Function<EasyRestContext, Map<?, ?>> getParamValues = EasyRestContext::getParametersValues;
        // Case 4: getParametersValues() – populated field → sorted copy
        final Function<EasyRestContext, Map<?, ?>> getParamValuesPopulated = ctx -> {
            Map<String, String[]> m = new HashMap<>();
            m.put("z", new String[]{"last"});
            m.put("a", new String[]{"first"});
            ctx.setParametersValues(m);
            return ctx.getParametersValues();
        };

        return Stream.of(
                Arguments.of("getParameters / null field",       getParams,              0, null),
                Arguments.of("getParameters / populated field",  getParamsPopulated,     2, "a"),
                Arguments.of("getParametersValues / null field", getParamValues,         0, null),
                Arguments.of("getParametersValues / populated",  getParamValuesPopulated,2, "a")
        );
    }

    /**
     * @param label         human-readable test name
     * @param setup         configures the context and returns the result map
     * @param expectedSize  0 → expect empty map, >0 → expect that size
     * @param expectedFirst null → not checked; otherwise must be the first key (sorted order)
     */
    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("mapGetterCases")
    void mapGetter_returnsNonNullSortedResult(final String label,
            final Function<EasyRestContext, Map<?, ?>> setup,
            final int expectedSize,
            final String expectedFirst) {
        final EasyRestContext ctx = new EasyRestContext();

        final Map<?, ?> result = setup.apply(ctx);

        assertNotNull(result, label + ": result must not be null");
        assertEquals(expectedSize, result.size(), label + ": unexpected size");
        if (expectedFirst != null) {
            assertEquals(expectedFirst, result.keySet().iterator().next(),
                    label + ": first key must reflect natural sort order");
        }
    }

    // ── equals() ─────────────────────────────────────────────────────────────
    //
    // Removed tests that did not exercise the production code:
    //   • equals_sameInstance  – tests the JVM (== short-circuit), not our code
    //   • equals_withNull      – assertNotEquals(null, ctx) never calls ctx.equals(null)
    //   • equals_withDifferentClass – same issue; Objects.equals dispatches on first arg

    static Stream<Arguments> equalsCases() {
        // equal pair: both empty
        final EasyRestContext emptyA = new EasyRestContext();
        final EasyRestContext emptyB = new EasyRestContext();

        // equal pair: same path
        final EasyRestContext pathA1 = new EasyRestContext();
        pathA1.setPath("pathA");
        final EasyRestContext pathA2 = new EasyRestContext();
        pathA2.setPath("pathA");

        // equal pair: same script + springBean
        final EasyRestContext beanA = new EasyRestContext();
        beanA.setScript("s");
        beanA.setSpringBean("b");
        final EasyRestContext beanB = new EasyRestContext();
        beanB.setScript("s");
        beanB.setSpringBean("b");

        // unequal pair: different path
        final EasyRestContext diffA = new EasyRestContext();
        diffA.setPath("pathA");
        final EasyRestContext diffB = new EasyRestContext();
        diffB.setPath("pathB");

        // unequal pair: different script
        final EasyRestContext scriptA = new EasyRestContext();
        scriptA.setScript("script1");
        final EasyRestContext scriptB = new EasyRestContext();
        scriptB.setScript("script2");

        // unequal pair: different springBean
        final EasyRestContext beanDiffA = new EasyRestContext();
        beanDiffA.setSpringBean("beanX");
        final EasyRestContext beanDiffB = new EasyRestContext();
        beanDiffB.setSpringBean("beanY");

        return Stream.of(
                Arguments.of("both empty → equal",                    emptyA,    emptyB,    true),
                Arguments.of("same path → equal",                     pathA1,    pathA2,    true),
                Arguments.of("same script+springBean → equal",        beanA,     beanB,     true),
                Arguments.of("different path → not equal",            diffA,     diffB,     false),
                Arguments.of("different script → not equal",          scriptA,   scriptB,   false),
                Arguments.of("different springBean → not equal",      beanDiffA, beanDiffB, false)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("equalsCases")
    void equals_correctlyComparesContexts(final String label,
            final EasyRestContext ctx1,
            final EasyRestContext ctx2,
            final boolean expectedEqual) {
        if (expectedEqual) {
            assertEquals(ctx1, ctx2, label);
        } else {
            assertNotEquals(ctx1, ctx2, label);
        }
    }

    // ── hashCode() ───────────────────────────────────────────────────────────
    //
    // Removed hashCode_withNullFields_doesNotThrowNPE because it only compared
    // the same hash value to itself (assertEquals(h, h)) — a tautology.

    @Test
    void hashCode_equalObjects_haveSameHashCode() {
        final EasyRestContext ctx1 = new EasyRestContext();
        ctx1.setPath("test");

        final EasyRestContext ctx2 = new EasyRestContext();
        ctx2.setPath("test");

        assertEquals(ctx1.hashCode(), ctx2.hashCode());
    }

    // ── toMap() ──────────────────────────────────────────────────────────────

    @Test
    void toMap_containsAllExpectedKeysAndValues() {
        final EasyRestContext ctx = new EasyRestContext();
        ctx.setPath("/test");
        ctx.setScript("return 'OK'");
        ctx.setSpringBean("myBean");

        final Map<String, Object> map = ctx.toMap();

        assertAll("toMap keys",
                () -> assertTrue(map.containsKey("path")),
                () -> assertTrue(map.containsKey("parameters")),
                () -> assertTrue(map.containsKey("parametersValues")),
                () -> assertTrue(map.containsKey("pathParameters")),
                () -> assertTrue(map.containsKey("body")),
                () -> assertTrue(map.containsKey("springBean")),
                () -> assertTrue(map.containsKey("script")),
                () -> assertTrue(map.containsKey("secret")),
                () -> assertTrue(map.containsKey("headers")),
                () -> assertTrue(map.containsKey("files")),
                () -> assertTrue(map.containsKey("response"))
        );
        assertEquals("/test",       map.get("path"));
        assertEquals("return 'OK'", map.get("script"));
        assertEquals("myBean",      map.get("springBean"));
    }

    // ── toString() ───────────────────────────────────────────────────────────

    @Test
    void toString_doesNotThrowAndIsNotNull() {
        final EasyRestContext ctx = new EasyRestContext();
        assertNotNull(ctx.toString());
    }
}

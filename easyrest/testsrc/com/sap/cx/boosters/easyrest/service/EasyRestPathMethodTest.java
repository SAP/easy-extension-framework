/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service;

import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.PK;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link EasyRestPathMethod}.
 */
@UnitTest
class EasyRestPathMethodTest {

    private static final PK PK_1 = PK.fromLong(1L);
    private static final PK PK_2 = PK.fromLong(2L);
    private static final EndpointType ENDPOINT = EndpointType.EASY_REST;

    // ── equals() ─────────────────────────────────────────────────────────────
    // Removed:
    //   equals_sameInstance  – duplicates equals_withSameFields (same assertion, same fields)
    //   equals_withNull      – assertNotEquals(null, pm) calls Objects.equals(null, pm),
    //                          never exercises pm.equals(null)

    static Stream<Arguments> equalsCases() {
        return Stream.of(
                Arguments.of("same fields → equal",
                        new EasyRestPathMethod(HTTPMethods.GET,  ENDPOINT, PK_1),
                        new EasyRestPathMethod(HTTPMethods.GET,  ENDPOINT, PK_1),
                        true),
                Arguments.of("different method → not equal",
                        new EasyRestPathMethod(HTTPMethods.GET,  ENDPOINT, PK_1),
                        new EasyRestPathMethod(HTTPMethods.POST, ENDPOINT, PK_1),
                        false),
                Arguments.of("different pk → not equal",
                        new EasyRestPathMethod(HTTPMethods.GET,  ENDPOINT, PK_1),
                        new EasyRestPathMethod(HTTPMethods.GET,  ENDPOINT, PK_2),
                        false)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("equalsCases")
    void equals_correctlyComparesPathMethods(final String label,
            final EasyRestPathMethod pm1,
            final EasyRestPathMethod pm2,
            final boolean expectedEqual) {
        if (expectedEqual) {
            assertEquals(pm1, pm2, label);
        } else {
            assertNotEquals(pm1, pm2, label);
        }
    }

    // ── hashCode() ───────────────────────────────────────────────────────────
    // Removed hashCode_isStable: assertEquals(pm.hashCode(), pm.hashCode()) is a
    // tautology — the same expression compared to itself always passes.

    @Test
    void hashCode_equalObjects_haveSameHashCode() {
        final EasyRestPathMethod pm1 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        final EasyRestPathMethod pm2 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        assertEquals(pm1.hashCode(), pm2.hashCode());
    }

    // ── Usable as Map key ────────────────────────────────────────────────────

    @Test
    void usedAsMapKey_twoEqualKeys_retrieveSameValue() {
        final Map<EasyRestPathMethod, String> map = new HashMap<>();
        final EasyRestPathMethod key1 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        final EasyRestPathMethod key2 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);

        map.put(key1, "value");
        assertEquals("value", map.get(key2));
    }

    // ── getters ──────────────────────────────────────────────────────────────

    @Test
    void getters_returnCorrectValues() {
        final EasyRestPathMethod pm = new EasyRestPathMethod(HTTPMethods.POST, ENDPOINT, PK_2);
        assertAll("getters",
                () -> assertEquals(HTTPMethods.POST, pm.getMethod()),
                () -> assertEquals(ENDPOINT, pm.getEndpointType()),
                () -> assertEquals(PK_2, pm.getPk())
        );
    }

    // ── toString() ───────────────────────────────────────────────────────────

    @Test
    void toString_containsRelevantFields() {
        final EasyRestPathMethod pm = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        final String str = pm.toString();
        assertAll("toString content",
                () -> assertTrue(str.contains("method"), "should contain 'method' key"),
                () -> assertTrue(str.contains("GET"),    "should contain method value")
        );
    }
}

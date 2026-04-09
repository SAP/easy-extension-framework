/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.service;

import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.PK;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link EasyRestPathMethod}.
 */
@UnitTest
public class EasyRestPathMethodTest {

    private static final PK PK_1 = PK.fromLong(1L);
    private static final PK PK_2 = PK.fromLong(2L);
    private static final EndpointType ENDPOINT = EndpointType.EASY_REST;

    // ── equals() ─────────────────────────────────────────────────────────────

    @Test
    public void equals_sameInstance_returnsTrue() {
        EasyRestPathMethod pm = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        EasyRestPathMethod pmAlias = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        assertEquals(pm, pmAlias);
    }

    @Test
    public void equals_withNull_returnsFalse() {
        EasyRestPathMethod pm = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        assertNotEquals(null, pm);
    }

    @Test
    public void equals_withSameFields_returnsTrue() {
        EasyRestPathMethod pm1 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        EasyRestPathMethod pm2 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        assertEquals(pm1, pm2);
    }

    @Test
    public void equals_differentMethod_returnsFalse() {
        EasyRestPathMethod pm1 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        EasyRestPathMethod pm2 = new EasyRestPathMethod(HTTPMethods.POST, ENDPOINT, PK_1);
        assertNotEquals(pm1, pm2);
    }

    @Test
    public void equals_differentPk_returnsFalse() {
        EasyRestPathMethod pm1 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        EasyRestPathMethod pm2 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_2);
        assertNotEquals(pm1, pm2);
    }

    // ── hashCode() ───────────────────────────────────────────────────────────

    @Test
    public void hashCode_equalObjects_haveSameHashCode() {
        EasyRestPathMethod pm1 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        EasyRestPathMethod pm2 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        assertEquals(pm1.hashCode(), pm2.hashCode());
    }

    @Test
    public void hashCode_isStable() {
        EasyRestPathMethod pm = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        assertEquals(pm.hashCode(), pm.hashCode());
    }

    // ── Usable as Map key ────────────────────────────────────────────────────

    @Test
    public void usedAsMapKey_twoEqualKeys_retrieveSameValue() {
        Map<EasyRestPathMethod, String> map = new HashMap<>();
        EasyRestPathMethod key1 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        EasyRestPathMethod key2 = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);

        map.put(key1, "value");
        assertEquals("value", map.get(key2));
    }

    // ── getters ──────────────────────────────────────────────────────────────

    @Test
    public void getters_returnCorrectValues() {
        EasyRestPathMethod pm = new EasyRestPathMethod(HTTPMethods.POST, ENDPOINT, PK_2);
        assertEquals(HTTPMethods.POST, pm.getMethod());
        assertEquals(ENDPOINT, pm.getEndpointType());
        assertEquals(PK_2, pm.getPk());
    }

    // ── toString() ───────────────────────────────────────────────────────────

    @Test
    public void toString_containsRelevantFields() {
        EasyRestPathMethod pm = new EasyRestPathMethod(HTTPMethods.GET, ENDPOINT, PK_1);
        String str = pm.toString();
        assertTrue(str.contains("method"));
        assertTrue(str.contains("GET"));
    }
}


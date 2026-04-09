/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link EasyRestContext}.
 */
@UnitTest
public class EasyRestContextTest {

    // ── getParameters() null-safety ──────────────────────────────────────────

    @Test
    public void getParameters_whenNull_returnsEmptyMap() {
        EasyRestContext ctx = new EasyRestContext();
        // parameters field not set → should return empty map, NOT throw NPE
        Map<String, String> result = ctx.getParameters();
        assertNotNull(result);
        assertTrue("Expected empty map when parameters are null", result.isEmpty());
    }

    @Test
    public void getParameters_whenSet_returnsSortedCopy() {
        EasyRestContext ctx = new EasyRestContext();
        Map<String, String> params = new HashMap<>();
        params.put("b", "2");
        params.put("a", "1");
        ctx.setParameters(params);

        Map<String, String> result = ctx.getParameters();
        assertNotNull(result);
        assertEquals(2, result.size());
        // TreeMap keys should be in natural order
        assertEquals("a", result.keySet().iterator().next());
    }

    // ── getParametersValues() null-safety ────────────────────────────────────

    @Test
    public void getParametersValues_whenNull_returnsEmptyMap() {
        EasyRestContext ctx = new EasyRestContext();
        Map<String, String[]> result = ctx.getParametersValues();
        assertNotNull(result);
        assertTrue("Expected empty map when parametersValues are null", result.isEmpty());
    }

    @Test
    public void getParametersValues_whenSet_returnsSortedCopy() {
        EasyRestContext ctx = new EasyRestContext();
        Map<String, String[]> params = new HashMap<>();
        params.put("z", new String[]{"last"});
        params.put("a", new String[]{"first"});
        ctx.setParametersValues(params);

        Map<String, String[]> result = ctx.getParametersValues();
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("a", result.keySet().iterator().next());
    }

    // ── equals() null-safety ─────────────────────────────────────────────────

    @Test
    public void equals_withAllNullFields_doesNotThrowNPE() {
        EasyRestContext ctx1 = new EasyRestContext();
        EasyRestContext ctx2 = new EasyRestContext();
        // Both have null path/springBean/script/body/easyRest — should not throw NPE
        boolean result = ctx1.equals(ctx2);
        assertTrue("Two empty contexts should be equal", result);
    }

    @Test
    public void equals_sameInstance_returnsTrue() {
        EasyRestContext ctx = new EasyRestContext();
        assertTrue(ctx.equals(ctx));
    }

    @Test
    public void equals_withNull_returnsFalse() {
        EasyRestContext ctx = new EasyRestContext();
        assertFalse(ctx.equals(null));
    }

    @Test
    public void equals_withDifferentClass_returnsFalse() {
        EasyRestContext ctx = new EasyRestContext();
        assertFalse(ctx.equals("not a context"));
    }

    @Test
    public void equals_withDifferentPath_returnsFalse() {
        EasyRestContext ctx1 = new EasyRestContext();
        ctx1.setPath("pathA");

        EasyRestContext ctx2 = new EasyRestContext();
        ctx2.setPath("pathB");

        assertFalse(ctx1.equals(ctx2));
    }

    @Test
    public void equals_withSamePath_returnsTrue() {
        EasyRestContext ctx1 = new EasyRestContext();
        ctx1.setPath("pathA");

        EasyRestContext ctx2 = new EasyRestContext();
        ctx2.setPath("pathA");

        assertTrue(ctx1.equals(ctx2));
    }

    // ── hashCode() consistency ───────────────────────────────────────────────

    @Test
    public void hashCode_withNullFields_doesNotThrowNPE() {
        EasyRestContext ctx = new EasyRestContext();
        // Should not throw NPE
        int hash = ctx.hashCode();
        assertEquals(ctx.hashCode(), hash);
    }

    @Test
    public void hashCode_equalObjects_haveSameHashCode() {
        EasyRestContext ctx1 = new EasyRestContext();
        ctx1.setPath("test");

        EasyRestContext ctx2 = new EasyRestContext();
        ctx2.setPath("test");

        assertEquals(ctx1.hashCode(), ctx2.hashCode());
    }

    // ── toMap() ──────────────────────────────────────────────────────────────

    @Test
    public void toMap_containsExpectedKeys() {
        EasyRestContext ctx = new EasyRestContext();
        ctx.setPath("/test");
        ctx.setScript("return 'OK'");
        ctx.setSpringBean("myBean");

        Map<String, Object> map = ctx.toMap();

        assertTrue(map.containsKey("path"));
        assertTrue(map.containsKey("parameters"));
        assertTrue(map.containsKey("pathParameters"));
        assertTrue(map.containsKey("body"));
        assertTrue(map.containsKey("springBean"));
        assertTrue(map.containsKey("script"));
        assertTrue(map.containsKey("secret"));
        assertTrue(map.containsKey("headers"));
        assertTrue(map.containsKey("files"));
        assertTrue(map.containsKey("response"));

        assertEquals("/test", map.get("path"));
        assertEquals("return 'OK'", map.get("script"));
        assertEquals("myBean", map.get("springBean"));
    }

    // ── toString() ───────────────────────────────────────────────────────────

    @Test
    public void toString_doesNotThrowNPE() {
        EasyRestContext ctx = new EasyRestContext();
        String result = ctx.toString();
        assertNotNull(result);
    }
}


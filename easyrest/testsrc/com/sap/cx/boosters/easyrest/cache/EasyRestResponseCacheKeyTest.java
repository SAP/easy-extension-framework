/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link EasyRestResponseCacheKey}.
 */
@UnitTest
public class EasyRestResponseCacheKeyTest {

    // ── getKey() / toString() ────────────────────────────────────────────────

    @Test
    public void getKey_withNullContext_doesNotThrowNPE() {
        EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(null);
        String result = key.getKey();
        assertNotNull(result);
        assertEquals("null-context", result);
    }

    @Test
    public void getKey_withNullEasyRest_doesNotThrowNPE() {
        EasyRestContext ctx = new EasyRestContext();
        // easyRest is null, parameters is null
        EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(ctx);
        String result = key.getKey();
        assertNotNull(result);
        // Should produce an empty string (no name prefix, no params)
        assertEquals("", result);
    }

    @Test
    public void getKey_withEasyRestAndParameters_buildsCorrectKey() {
        EasyRestContext ctx = new EasyRestContext();

        EasyRestModel model = new EasyRestModel();
        model.setName("myService");
        ctx.setEasyRest(model);

        Map<String, String> params = new HashMap<>();
        params.put("foo", "bar");
        ctx.setParameters(params);

        EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(ctx);
        String result = key.getKey();
        assertTrue("Key should start with service name", result.startsWith("myService#"));
        assertTrue("Key should contain parameter", result.contains("foo:bar#"));
    }

    @Test
    public void getKey_withEasyRestAndNoParameters_containsOnlyName() {
        EasyRestContext ctx = new EasyRestContext();

        EasyRestModel model = new EasyRestModel();
        model.setName("service");
        ctx.setEasyRest(model);
        // parameters not set → empty map

        EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(ctx);
        String result = key.getKey();
        assertEquals("service#", result);
    }

    // ── equals() ─────────────────────────────────────────────────────────────

    @Test
    public void equals_sameInstance_returnsTrue() {
        EasyRestContext ctx = new EasyRestContext();
        EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(ctx);
        assertTrue(key.equals(key));
    }

    @Test
    public void equals_withNull_returnsFalse() {
        EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(new EasyRestContext());
        assertFalse(key.equals(null));
    }

    @Test
    public void equals_twoKeysWithSameEmptyContext_returnsTrue() {
        EasyRestResponseCacheKey key1 = new EasyRestResponseCacheKey(new EasyRestContext());
        EasyRestResponseCacheKey key2 = new EasyRestResponseCacheKey(new EasyRestContext());
        assertTrue(key1.equals(key2));
    }

    @Test
    public void equals_twoKeysWithDifferentPaths_returnsFalse() {
        EasyRestContext ctx1 = new EasyRestContext();
        ctx1.setPath("pathA");

        EasyRestContext ctx2 = new EasyRestContext();
        ctx2.setPath("pathB");

        EasyRestResponseCacheKey key1 = new EasyRestResponseCacheKey(ctx1);
        EasyRestResponseCacheKey key2 = new EasyRestResponseCacheKey(ctx2);

        assertFalse(key1.equals(key2));
    }

    // ── hashCode() ───────────────────────────────────────────────────────────

    @Test
    public void hashCode_withNullContext_doesNotThrowNPE() {
        EasyRestResponseCacheKey key = new EasyRestResponseCacheKey(null);
        int hash = key.hashCode();
        assertEquals(key.hashCode(), hash);
    }

    @Test
    public void hashCode_equalObjects_haveSameHashCode() {
        EasyRestContext ctx1 = new EasyRestContext();
        ctx1.setPath("same");

        EasyRestContext ctx2 = new EasyRestContext();
        ctx2.setPath("same");

        EasyRestResponseCacheKey key1 = new EasyRestResponseCacheKey(ctx1);
        EasyRestResponseCacheKey key2 = new EasyRestResponseCacheKey(ctx2);

        assertEquals(key1.hashCode(), key2.hashCode());
    }
}


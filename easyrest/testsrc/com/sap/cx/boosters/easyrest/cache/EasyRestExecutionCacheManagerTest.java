/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.ehcache.Cache;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * Unit tests for {@link EasyRestExecutionCacheManager}.
 */
@UnitTest
public class EasyRestExecutionCacheManagerTest {

    private EasyRestExecutionCacheManager manager;

    @Before
    public void setUp() {
        manager = new EasyRestExecutionCacheManager();
    }

    // ── getCache() ───────────────────────────────────────────────────────────

    @Test
    public void getCache_whenCacheTTLIsNull_returnsNull() {
        EasyRestModel model = new EasyRestModel();
        model.setName("svc");
        model.setCacheTTL(null);

        assertNull("No cache should be created when TTL is null", manager.getCache(model));
    }

    @Test
    public void getCache_whenCacheTTLIsMinusOne_returnsNull() {
        EasyRestModel model = new EasyRestModel();
        model.setName("svc");
        model.setCacheTTL(-1);

        assertNull("No cache should be created when TTL is -1", manager.getCache(model));
    }

    @Test
    public void getCache_whenCacheTTLIsPositive_returnsCacheInstance() {
        EasyRestModel model = new EasyRestModel();
        model.setName("testSvcGetCache_" + System.nanoTime());
        model.setCacheTTL(60);

        Cache<String, Object> cache = manager.getCache(model);
        assertNotNull("Cache should be created for positive TTL", cache);
    }

    @Test
    public void getCache_calledTwice_returnsSameInstance() {
        EasyRestModel model = new EasyRestModel();
        model.setName("testSvcSameInstance_" + System.nanoTime());
        model.setCacheTTL(60);

        Cache<String, Object> first = manager.getCache(model);
        Cache<String, Object> second = manager.getCache(model);
        assertSame("Same cache instance should be returned on repeated calls", first, second);
    }

    // ── removeCache() ────────────────────────────────────────────────────────

    @Test
    public void removeCache_whenCacheDoesNotExist_doesNotThrow() {
        EasyRestModel model = new EasyRestModel();
        model.setName("nonExistentCache_" + System.nanoTime());
        // Should not throw any exception
        manager.removeCache(model);
    }

    @Test
    public void removeCache_afterGetCache_allowsNewCacheToBeCreated() {
        EasyRestModel model = new EasyRestModel();
        model.setName("testSvcRecreate_" + System.nanoTime());
        model.setCacheTTL(60);

        Cache<String, Object> original = manager.getCache(model);
        assertNotNull(original);

        // Remove the cache
        manager.removeCache(model);

        // Should be able to get a new cache without exception
        Cache<String, Object> recreated = manager.getCache(model);
        assertNotNull("A new cache should be created after removal", recreated);
    }
}


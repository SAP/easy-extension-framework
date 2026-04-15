/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.ehcache.Cache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for {@link EasyRestExecutionCacheManager}.
 */
@UnitTest
class EasyRestExecutionCacheManagerTest {

    private EasyRestExecutionCacheManager manager;

    @BeforeEach
    void setUp() {
        manager = new EasyRestExecutionCacheManager();
    }

    // ── getCache(): TTL values that must produce no cache ────────────────────
    // null and -1 are both sentinel values meaning "no caching".

    @ParameterizedTest(name = "[{index}] cacheTTL={0} → null")
    @NullSource
    @ValueSource(ints = {-1})
    void getCache_whenCachingDisabledTTL_returnsNull(final Integer ttl) {
        final EasyRestModel model = new EasyRestModel();
        model.setName("svc");
        model.setCacheTTL(ttl);

        assertNull(manager.getCache(model), "No cache should be created when TTL is " + ttl);
    }

    // ── getCache(): positive TTL creates and reuses a cache instance ─────────

    @Test
    void getCache_whenCacheTTLIsPositive_returnsCacheInstance() {
        final EasyRestModel model = new EasyRestModel();
        model.setName("testSvcGetCache_" + System.nanoTime());
        model.setCacheTTL(60);

        assertNotNull(manager.getCache(model), "Cache should be created for positive TTL");
    }

    @Test
    void getCache_calledTwice_returnsSameInstance() {
        final EasyRestModel model = new EasyRestModel();
        model.setName("testSvcSameInstance_" + System.nanoTime());
        model.setCacheTTL(60);

        final Cache<String, Object> first = manager.getCache(model);
        final Cache<String, Object> second = manager.getCache(model);
        assertSame(first, second, "Same cache instance should be returned on repeated calls");
    }

    // ── removeCache() ────────────────────────────────────────────────────────

    @Test
    void removeCache_whenCacheDoesNotExist_doesNotThrow() {
        final EasyRestModel model = new EasyRestModel();
        model.setName("nonExistentCache_" + System.nanoTime());
        // Should not throw any exception
        manager.removeCache(model);
    }

    @Test
    void removeCache_afterGetCache_allowsNewCacheToBeCreated() {
        final EasyRestModel model = new EasyRestModel();
        model.setName("testSvcRecreate_" + System.nanoTime());
        model.setCacheTTL(60);

        assertNotNull(manager.getCache(model));

        manager.removeCache(model);

        assertNotNull(manager.getCache(model), "A new cache should be created after removal");
    }
}

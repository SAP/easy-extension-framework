/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import org.ehcache.Cache;
import org.ehcache.CacheManager;
import org.ehcache.config.builders.CacheConfigurationBuilder;
import org.ehcache.config.builders.CacheManagerBuilder;
import org.ehcache.config.builders.ExpiryPolicyBuilder;
import org.ehcache.config.builders.ResourcePoolsBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

import static com.sap.cx.boosters.easyrest.constants.EasyrestConstants.DEFAULT_MAX_ELEMENTS_IN_CACHE;

public class EasyRestExecutionCacheManager {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestExecutionCacheManager.class);
    private static final String CACHE_NAME_PREFIX = "easyrestservice:";

    // A shared CacheManager for the app
    private static final CacheManager cacheManager =
            CacheManagerBuilder.newCacheManagerBuilder().build(true);

    // Track created caches to allow removal
    private final ConcurrentHashMap<String, Cache<String, Object>> caches = new ConcurrentHashMap<>();

    public Cache<String, Object> getCache(EasyRestModel easyRest) {
        if (easyRest.getCacheTTL() == null || easyRest.getCacheTTL() == -1) {
            return null;
        }

        final String name = CACHE_NAME_PREFIX + easyRest.getName();
        LOG.debug("Getting cache {}", name);

        // Synchronized to prevent race between removeCache and getCache which could cause
        // "cache already exists" errors if the same name is removed and re-created concurrently.
        synchronized (caches) {
            return caches.computeIfAbsent(name, n -> {
                LOG.info("Cache {} not found. Creating new...", n);

                var cacheConfig = CacheConfigurationBuilder
                        .newCacheConfigurationBuilder(String.class, Object.class,
                                ResourcePoolsBuilder.heap(DEFAULT_MAX_ELEMENTS_IN_CACHE))
                        .withExpiry(ExpiryPolicyBuilder.timeToLiveExpiration(
                                Duration.ofSeconds(easyRest.getCacheTTL())))
                        .build();

                return cacheManager.createCache(n, cacheConfig);
            });
        }
    }

    /**
     * Called by EasyRestAfterSaveListener to remove the cache when the service definition changes
     */
    public void removeCache(EasyRestModel easyRest) {
        final String name = CACHE_NAME_PREFIX + easyRest.getName();
        LOG.debug("Removing cache {} if exists", name);

        synchronized (caches) {
            Cache<String, Object> cache = caches.remove(name);
            if (cache != null) {
                cacheManager.removeCache(name);
            }
        }
    }
}

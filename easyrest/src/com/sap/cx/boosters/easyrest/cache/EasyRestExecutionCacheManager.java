/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import net.sf.ehcache.Cache;
import net.sf.ehcache.CacheManager;
import net.sf.ehcache.config.CacheConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.sap.cx.boosters.easyrest.constants.EasyRestConstants.DEFAULT_MAX_ELEMENTS_IN_CACHE;

public class EasyRestExecutionCacheManager {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestExecutionCacheManager.class);
    private static final String CACHE_NAME_PREFIX = "easyrestservice:";

    public Cache getCache(EasyRestModel easyRest) {
    	
    	if (easyRest.getCacheTTL() == null || easyRest.getCacheTTL() == -1)
    	{
    		return null;
    	}
    	
        final CacheManager cacheManager = CacheManager.getInstance();
        final String name = CACHE_NAME_PREFIX + easyRest.getName();
        LOG.debug("Getting cache {}", name);
        Cache cache = cacheManager.getCache(name);

        if (cache == null) {
        	synchronized(this){
	            LOG.info("Cache {} not found. Creating new...", name);
	            CacheConfiguration config = new CacheConfiguration(name, DEFAULT_MAX_ELEMENTS_IN_CACHE);
	            config.setCopyOnRead(true);
	            config.setCopyOnWrite(true);
	            config.setTimeToLiveSeconds(easyRest.getCacheTTL());
	            cache = new Cache(config);
	            cacheManager.addCache(cache);
        	}
        }
        return cache;
    }
    
    /**
     * Called by EasyRestAfterSaveListener to remove the cache when the service definition change
     * @param easyRest the easy rest model instance
     */
    public void removeCache(EasyRestModel easyRest) {
    	final CacheManager cacheManager = CacheManager.getInstance();
        final String name = CACHE_NAME_PREFIX + easyRest.getName();
        LOG.debug("Removing cache {}  if exists", name);
        cacheManager.removeCache(name);
    }

}

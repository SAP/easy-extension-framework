package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import net.sf.ehcache.Cache;
import net.sf.ehcache.CacheManager;
import net.sf.ehcache.config.CacheConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.sap.cx.boosters.easyrest.constants.EasyRestConstants.DEFAULT_MAX_ELEMENTS_IN_CACHE;

public class EasyRestScriptExecutionCacheManager {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestScriptExecutionCacheManager.class);

    public Cache getCache(EasyRestModel easyRest) {
        final CacheManager cacheManager = CacheManager.getInstance();
        final String name = "easyrest:"+easyRest.getName();
        LOG.info("Getting cache " + name);
        Cache cache = cacheManager.getCache(name);

        if (cache == null) {
            LOG.info("Cache " + name + " not found. Creating new...");
            CacheConfiguration config = new CacheConfiguration(name, DEFAULT_MAX_ELEMENTS_IN_CACHE);
            config.setCopyOnRead(true);
            config.setCopyOnWrite(true);
            config.setTimeToLiveSeconds(easyRest.getCacheTTL());
            config.setTimeToIdleSeconds(easyRest.getCacheTTL());
            cache = new Cache(config);
            cacheManager.addCache(cache);
        }
        return cache;
    }

}

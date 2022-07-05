/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.sap.cx.boosters.easyrest.cache.EasyRestExecutionCacheManager;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import de.hybris.platform.core.PK;

import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.model.ModelService;

/**
 * 
 * This is the listener for <i>EasyRestRequestToClearCacheEvent</i> cluster event to clear <i>easyRestPathCacheRegion</i> and invalidate <i>EasyRestCacheRegion</i> on each node
 *  
 * @author Yannick Robin
 *
 */
public class EasyRestRequestToClearCacheEventListener extends AbstractEventListener<EasyRestRequestToClearCacheEvent> {
    private CacheRegionProvider cacheRegionProvider;
    
    @Autowired
	private EasyRestExecutionCacheManager easyRestExecutionCacheManager;
    
    @Autowired
    private ModelService modelService;
    
    private static final Logger LOG = LoggerFactory.getLogger(EasyRestRequestToClearCacheEventListener.class);

    public void onEvent(final EasyRestRequestToClearCacheEvent event)
	{		
    	LOG.debug("Clear easyRestPathCacheRegion");    	
		CacheRegion easyRestPathCacheRegion = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);
		easyRestPathCacheRegion.clearCache();
	
		final PK pk = event.getPk();
		LOG.debug("Invalidate easyRestCacheRegion for pk {}", pk);
		EasyRestModel easyRest = modelService.get(pk);
		easyRestExecutionCacheManager.removeCache(easyRest);
	}
    
    public void setCacheRegionProvider(final CacheRegionProvider cacheRegionProvider)
    {
        this.cacheRegionProvider = cacheRegionProvider;
    }
    
}
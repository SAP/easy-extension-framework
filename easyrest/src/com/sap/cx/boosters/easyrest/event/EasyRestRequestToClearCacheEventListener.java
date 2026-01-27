/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.event;

import com.sap.cx.boosters.easyrest.cache.EasyRestExecutionCacheManager;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.exceptions.ModelLoadingException;
import de.hybris.platform.servicelayer.model.ModelService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 
 * This is the listener for <i>EasyRestRequestToClearCacheEvent</i> cluster event to clear <i>easyRestPathCacheRegion</i> and invalidate <i>EasyRestCacheRegion</i> on each node
 *  
 * @author Yannick Robin
 *
 */
public class EasyRestRequestToClearCacheEventListener extends AbstractEventListener<EasyRestRequestToClearCacheEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestRequestToClearCacheEventListener.class);

    private CacheRegionProvider cacheRegionProvider;
    
    @Autowired
	private EasyRestExecutionCacheManager easyRestExecutionCacheManager;
    
    @Autowired
    private ModelService modelService;

    public void onEvent(final EasyRestRequestToClearCacheEvent event)
	{		
    	LOG.debug("Clear easyRestPathCacheRegion");    	
		var easyRestPathCacheRegion = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").getFirst();
		easyRestPathCacheRegion.clearCache();
	
		final var pk = event.getPk();
		LOG.debug("Invalidate easyRestCacheRegion for pk {}", pk);
        try {
            EasyRestModel easyRest = modelService.get(pk);
            easyRestExecutionCacheManager.removeCache(easyRest);
        }catch (ModelLoadingException exception) {
            LOG.debug("No easy rest model found for the pk '{}'", pk, exception);
        }
	}
    
    public void setCacheRegionProvider(final CacheRegionProvider cacheRegionProvider)
    {
        this.cacheRegionProvider = cacheRegionProvider;
    }
    
}

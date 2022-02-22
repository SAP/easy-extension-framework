package com.sap.cx.boosters.easyrest.event;

import java.util.Collection;

import org.springframework.beans.factory.annotation.Autowired;

import com.sap.cx.boosters.easyrest.cache.EasyRestExecutionCacheManager;
import com.sap.cx.boosters.easyrest.constants.EasyRestConstants;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import de.hybris.platform.core.PK;
import de.hybris.platform.tx.AfterSaveEvent;
import de.hybris.platform.tx.AfterSaveListener;

import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.CacheRegionProvider;
import de.hybris.platform.servicelayer.model.ModelService;

public class EasyRestAfterSaveListener implements AfterSaveListener {
    private CacheRegionProvider cacheRegionProvider;
    
    @Autowired
	private EasyRestExecutionCacheManager cacheManager;
    
    @Autowired
    private ModelService modelService;

    @Override
    public void afterSave(final Collection<AfterSaveEvent> events)
	{
		for (final AfterSaveEvent event : events)
		{
			final PK pk = event.getPk();				
			if (pk.getTypeCode() == EasyRestConstants.ITEM_TYPE_CODE_EASYREST)
			{
				CacheRegion region = cacheRegionProvider.getRegionByName("easyRestPathCacheRegion").get(0);
				region.clearCache();
				
				EasyRestModel easyRest = modelService.get(pk);
				cacheManager.removeCache(easyRest);
			}
		}
	}
    
    public void setCacheRegionProvider(final CacheRegionProvider cacheRegionProvider)
    {
        this.cacheRegionProvider = cacheRegionProvider;
    }
    
}
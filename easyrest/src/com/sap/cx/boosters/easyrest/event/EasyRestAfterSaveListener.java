package com.sap.cx.boosters.easyrest.event;

import java.util.Collection;

import com.sap.cx.boosters.easyrest.constants.EasyRestConstants;

import de.hybris.platform.core.PK;
import de.hybris.platform.tx.AfterSaveEvent;
import de.hybris.platform.tx.AfterSaveListener;

import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.CacheRegionProvider;

public class EasyRestAfterSaveListener implements AfterSaveListener {
    private CacheRegionProvider cacheRegionProvider;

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
			}
		}
	}
    
    public void setCacheRegionProvider(final CacheRegionProvider cacheRegionProvider)
    {
        this.cacheRegionProvider = cacheRegionProvider;
    }
    
}
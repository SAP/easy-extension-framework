package com.sap.cx.boosters.easy.core.regioncache;

import de.hybris.platform.regioncache.CacheRegionsHolder;
import de.hybris.platform.regioncache.DefaultCacheConfiguration;
import de.hybris.platform.regioncache.invalidation.InvalidationFilter;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.CacheRegionResolver;

import java.util.List;

public class EasyCacheConfiguration extends DefaultCacheConfiguration {

    private CacheRegionsHolder cacheRegionsHolder;

    public EasyCacheConfiguration(CacheRegionsHolder cacheRegionsHolder, List<InvalidationFilter> invalidationFilters, List<CacheRegionResolver> resolvers) {
        super(cacheRegionsHolder, invalidationFilters, resolvers);
        this.cacheRegionsHolder = cacheRegionsHolder;
    }

    public EasyCacheConfiguration(List<CacheRegion> regions, List<InvalidationFilter> invalidationFilters, List<CacheRegionResolver> resolvers) {
        super(regions, invalidationFilters, resolvers);
    }

    @Override
    public List<CacheRegion> getRegions() {
        if (cacheRegionsHolder != null) {
            return cacheRegionsHolder.getRegions().stream().toList();
        }
        return super.getRegions();
    }

}

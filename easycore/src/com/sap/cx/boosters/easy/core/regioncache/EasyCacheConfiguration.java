package com.sap.cx.boosters.easy.core.regioncache;

import de.hybris.platform.regioncache.CacheRegionsHolder;
import de.hybris.platform.regioncache.DefaultCacheConfiguration;
import de.hybris.platform.regioncache.invalidation.InvalidationFilter;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.CacheRegionResolver;

import java.util.List;

public class EasyCacheConfiguration extends DefaultCacheConfiguration {

    private CacheRegionsHolder cacheRegionsHolder;

    public EasyCacheConfiguration(final CacheRegionsHolder cacheRegionsHolder, final List<InvalidationFilter> invalidationFilters, final List<CacheRegionResolver> resolvers) {
        super(cacheRegionsHolder, invalidationFilters, resolvers);
        this.cacheRegionsHolder = cacheRegionsHolder;
    }

    public EasyCacheConfiguration(final List<CacheRegion> regions, final List<InvalidationFilter> invalidationFilters, final List<CacheRegionResolver> resolvers) {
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

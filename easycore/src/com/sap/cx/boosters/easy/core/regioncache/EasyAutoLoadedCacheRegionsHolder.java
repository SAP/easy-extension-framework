package com.sap.cx.boosters.easy.core.regioncache;

import com.google.common.collect.Collections2;
import de.hybris.platform.regioncache.AutoLoadedCacheRegionsHolder;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.CacheRegionRegistrar;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

@Component
public class EasyAutoLoadedCacheRegionsHolder extends AutoLoadedCacheRegionsHolder {
    @Autowired
    private Map<String, CacheRegionRegistrar> registrars;

    public EasyAutoLoadedCacheRegionsHolder(final Collection<CacheRegion> staticRegions) {
        super(staticRegions);
    }

    @Override
    public Collection<CacheRegion> getRegions() {
        final Collection<CacheRegion> regions = new ArrayList<>(Collections2.transform(registrars.values(), CacheRegionRegistrar::getRegion));
        return Collections.unmodifiableCollection(regions);
    }

}

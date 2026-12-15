package com.sap.cx.boosters.easy.core.regioncache;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import de.hybris.platform.regioncache.CacheRegionsHolder;
import de.hybris.platform.regioncache.RegionRegistryAllocationStrategy;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.RegionType;
import de.hybris.platform.regioncache.region.impl.DefaultCacheRegionProvider;

import jakarta.annotation.Resource;
import java.util.*;

public class EasyCacheRegionProvider extends DefaultCacheRegionProvider {

    private RegionRegistryAllocationStrategy regionRegistryAllocationStrategy;

    private CacheRegionsHolder cacheRegionsHolder;

    public EasyCacheRegionProvider(final Collection<CacheRegion> cacheRegions) {
        super(cacheRegions);
    }

    public EasyCacheRegionProvider(final CacheRegionsHolder cacheRegionsHolder) {
        super(cacheRegionsHolder);
        this.cacheRegionsHolder = cacheRegionsHolder;
    }

    public void reloadCacheRegions() {
        final Collection<CacheRegion> cacheRegions = Optional.ofNullable(cacheRegionsHolder.getRegions())
                .orElseGet(this::createDefaultRegion);

        final List<CacheRegion> reloadableRegions = new ArrayList<>(5);
        final Map<String, List<CacheRegion>> reloadableRegionsSingletonCollections = new HashMap<>();
        final Map<String, CacheRegion> reloadableManualRegions = new HashMap<>();
        final List<CacheRegion> reloadableRegularRegions = new ArrayList<>(5);
        final Map<String, CacheRegion> reloadableAllTypeRegions = new HashMap<>();
        final List<CacheRegion> reloadableQueryTypeRegions = new ArrayList<>(5);
        final Map<String, List<CacheRegion>> reloadableRegionTypes = new HashMap<>();

        for (final CacheRegion cacheRegion : cacheRegions) {
            validateCacheRegion(cacheRegion);
            reloadableRegions.add(cacheRegion);
            reloadableRegionsSingletonCollections.put(cacheRegion.getName(), Collections.singletonList(cacheRegion));
            categorizeCacheRegion(cacheRegion, reloadableManualRegions, reloadableRegularRegions, reloadableQueryTypeRegions);
            categorizeCacheRegionTypes(cacheRegion, reloadableAllTypeRegions, reloadableRegionTypes);
        }

        validateAllTypeRegions(reloadableAllTypeRegions);

        allRegions = ImmutableList.copyOf(reloadableRegions);
        regionsSingletonCollections = ImmutableMap.copyOf(reloadableRegionsSingletonCollections);
        manualRegions = ImmutableMap.copyOf(reloadableManualRegions);
        regularRegions = ImmutableList.copyOf(reloadableRegularRegions);
        allTypeRegion = reloadableAllTypeRegions.isEmpty() ? null : reloadableAllTypeRegions.values().iterator().next();
        regionsTypes = ImmutableMap.copyOf(reloadableRegionTypes);
        queryTypeRegions = ImmutableList.copyOf(reloadableQueryTypeRegions);
    }

    private void validateCacheRegion(final CacheRegion cacheRegion) {
        if (cacheRegion == null) {
            throw new IllegalArgumentException("NULL region found in configuration.");
        }
    }

    private void categorizeCacheRegion(final CacheRegion cacheRegion, final Map<String, CacheRegion> reloadableManualRegions,
                                       final List<CacheRegion> reloadableRegularRegions, final List<CacheRegion> reloadableQueryTypeRegions) {
        if (isManualRegion(cacheRegion)) {
            reloadableManualRegions.put(cacheRegion.getName(), cacheRegion);
        } else {
            reloadableRegularRegions.add(cacheRegion);
            if (regionRegistryAllocationStrategy.isRegionRequiresRegistry(cacheRegion)) {
                reloadableQueryTypeRegions.add(cacheRegion);
            }
        }
    }

    private void categorizeCacheRegionTypes(final CacheRegion cacheRegion, final Map<String, CacheRegion> reloadableAllTypeRegions,
                                            final Map<String, List<CacheRegion>> reloadableRegionTypes) {
        final String[] types = cacheRegion.getHandledTypes();
        if (types != null) {
            for (final String type : types) {
                if (type != null && !type.isEmpty()) {
                    if (RegionType.ALL_TYPES.value().equals(type)) {
                        reloadableAllTypeRegions.put(cacheRegion.getName(), cacheRegion);
                    } else {
                        reloadableRegionTypes
                                .computeIfAbsent(type, k -> new ArrayList<>(5))
                                .add(cacheRegion);
                    }
                }
            }
        }
    }

    private void validateAllTypeRegions(final Map<String, CacheRegion> reloadableAllTypeRegions) {
        if (reloadableAllTypeRegions.size() > 1) {
            throw new IllegalArgumentException("Configuration error expected at most one ALL_TYPES region. Found "
                    + reloadableAllTypeRegions.size());
        }
    }

    @Override
    @Resource(name = "regionRegistryAllocationStrategy")
    public void setRegionRegistryAllocationStrategy(final RegionRegistryAllocationStrategy regionRegistryAllocationStrategy) {
        super.setRegionRegistryAllocationStrategy(regionRegistryAllocationStrategy);
        this.regionRegistryAllocationStrategy = regionRegistryAllocationStrategy;
    }
}

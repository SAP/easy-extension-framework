package com.sap.cx.boosters.easy.core.regioncache;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import de.hybris.platform.regioncache.CacheRegionsHolder;
import de.hybris.platform.regioncache.RegionRegistryAllocationStrategy;
import de.hybris.platform.regioncache.region.CacheRegion;
import de.hybris.platform.regioncache.region.RegionType;
import de.hybris.platform.regioncache.region.impl.DefaultCacheRegionProvider;
import org.apache.log4j.Logger;

import javax.annotation.Resource;
import java.util.*;

public class EasyCacheRegionProvider extends DefaultCacheRegionProvider {

    private static final Logger LOGGER = Logger.getLogger(DefaultCacheRegionProvider.class);

    private RegionRegistryAllocationStrategy regionRegistryAllocationStrategy;

    private CacheRegionsHolder cacheRegionsHolder;

    public EasyCacheRegionProvider(Collection<CacheRegion> cacheRegions) {
        super(cacheRegions);
    }

    public EasyCacheRegionProvider(CacheRegionsHolder cacheRegionsHolder) {
        super(cacheRegionsHolder);
        this.cacheRegionsHolder = cacheRegionsHolder;
    }

    public void reloadCacheRegions() {
        {
            Collection<CacheRegion> cacheRegions = cacheRegionsHolder.getRegions();
            if (cacheRegions == null || cacheRegions.isEmpty()) {
                LOGGER.warn("No region definition found creating default region");
                cacheRegions = createDefaultRegion();
            }

            final List<CacheRegion> allRegions_ = new ArrayList<>(5);
            final Map<String, List<CacheRegion>> regionsSingletonCollections_ = new HashMap<>();
            final Map<String, CacheRegion> manualRegions_ = new HashMap<>();
            final List<CacheRegion> regularRegions_ = new ArrayList<>(5);
            final Map<String, CacheRegion> allTypeRegions_ = new HashMap<>();
            final List<CacheRegion> queryTypeRegions_ = new ArrayList<>(5);

            Map<String, List<CacheRegion>> regionsTypes_ = new HashMap<>();

            for (final CacheRegion cacheRegion : cacheRegions) {
                if (cacheRegion == null) {
                    throw new IllegalArgumentException("NULL region found in configuration.");
                }

                allRegions_.add(cacheRegion);
                regionsSingletonCollections_.put(cacheRegion.getName(), Collections.singletonList(cacheRegion));

                // manual / regular (non-manual)
                if (isManualRegion(cacheRegion)) {
                    manualRegions_.put(cacheRegion.getName(), cacheRegion);
                } else {
                    regularRegions_.add(cacheRegion);

                    if (regionRegistryAllocationStrategy.isRegionRequiresRegistry(cacheRegion)) {
                        queryTypeRegions_.add(cacheRegion);
                    }
                }

                // types
                final String[] types = cacheRegion.getHandledTypes();
                if (types != null) {
                    for (final String type : types) {
                        if (type != null && !type.isEmpty()) {
                            if (RegionType.ALL_TYPES.value().equals(type)) {
                                allTypeRegions_.put(cacheRegion.getName(), cacheRegion);
                            } else {
                                List<CacheRegion> regionMap = regionsTypes_.computeIfAbsent(type, k -> new ArrayList<>(5));
                                regionMap.add(cacheRegion);
                            }
                        }
                    }
                }
            }

            // securing regionsTypes map
            {
                final Map<String, List<CacheRegion>> regionsTypesTmp_ = new HashMap<>();
                final Set<Map.Entry<String, List<CacheRegion>>> entrySet = regionsTypes_.entrySet();
                for (final Map.Entry<String, List<CacheRegion>> entry : entrySet) {
                    regionsTypesTmp_.put(entry.getKey(), entry.getValue());
                }
                regionsTypes_ = regionsTypesTmp_;
            }

            if (allTypeRegions_.size() > 1) {
                throw new IllegalArgumentException("Configuration error expected at most one ALL_TYPES region. Found "
                        + allTypeRegions_.size());
            }

            allRegions = ImmutableList.copyOf(allRegions_);
            regionsSingletonCollections = ImmutableMap.copyOf(regionsSingletonCollections_);
            manualRegions = ImmutableMap.copyOf(manualRegions_);
            regularRegions = ImmutableList.copyOf(regularRegions_);
            allTypeRegion = allTypeRegions_.isEmpty() ? null : allTypeRegions_.values().iterator().next();
            regionsTypes = regionsTypes_; // we do not expose regionsTypes
            queryTypeRegions = ImmutableList.copyOf(queryTypeRegions_);
        }
    }

    @Resource(name = "regionRegistryAllocationStrategy")
    public void setRegionRegistryAllocationStrategy(final RegionRegistryAllocationStrategy regionRegistryAllocationStrategy) {
        super.setRegionRegistryAllocationStrategy(regionRegistryAllocationStrategy);
        this.regionRegistryAllocationStrategy = regionRegistryAllocationStrategy;
    }
}

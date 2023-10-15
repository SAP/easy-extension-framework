package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import de.hybris.platform.regioncache.region.CacheRegion;

import java.util.List;

public class EasyExtensionCacheTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private List<CacheRegion> cacheRegions;

    @Override
    public void processTask(EasyExtensionTaskModel task) {
        cacheRegions.forEach(CacheRegion::clearCache);
    }


    public void setCacheRegions(List<CacheRegion> cacheRegions) {
        this.cacheRegions = cacheRegions;
    }
}

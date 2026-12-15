package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import de.hybris.platform.regioncache.region.CacheRegion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class EasyExtensionCacheTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCacheTaskProcessor.class);

    private List<CacheRegion> cacheRegions = List.of();

    @Override
    public void processTask(final EasyExtensionTaskModel task) {
        LOG.info("Executing cache clear task for easy extension '{}' – clearing {} cache region(s).",
                getExtension(task).getId(), cacheRegions.size());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(),
                String.format("Clearing %d cache region(s) for extension '%s'.", cacheRegions.size(), getExtension(task).getId()));
        cacheRegions.forEach(CacheRegion::clearCache);
        LOG.info("Executed cache clear task for easy extension '{}'.", getExtension(task).getId());
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(),
                String.format("Cache cleared successfully for extension '%s'.", getExtension(task).getId()));
    }

    public void setCacheRegions(final List<CacheRegion> cacheRegions) {
        this.cacheRegions = cacheRegions;
    }
}

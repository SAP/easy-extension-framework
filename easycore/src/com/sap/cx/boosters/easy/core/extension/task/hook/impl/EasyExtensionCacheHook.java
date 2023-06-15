package com.sap.cx.boosters.easy.core.extension.task.hook.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.regioncache.region.CacheRegion;

import java.util.List;

public class EasyExtensionCacheHook extends AbstractEasyExtensionTaskHook {

    private List<CacheRegion> cacheRegions;

    @Override
    protected boolean canHandleBefore(EasyExtension extension, EasyExtensionActionParameters parameters) {
        return false;
    }

    @Override
    protected boolean canHandleAfter(EasyExtension extension, EasyExtensionActionParameters parameters) {
        return !(parameters.isReinstall() || parameters.isStartup() || parameters.isUninstall());
    }

    @Override
    public EasyExtensionTaskResult performBefore(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    public EasyExtensionTaskResult performAfter(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        cacheRegions.forEach(CacheRegion::clearCache);
        return EasyExtensionTaskResult.SUCCESS;
    }


    public void setCacheRegions(List<CacheRegion> cacheRegions) {
        this.cacheRegions = cacheRegions;
    }
}

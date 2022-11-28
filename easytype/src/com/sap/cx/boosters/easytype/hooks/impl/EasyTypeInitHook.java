/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.hooks.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionInitHook;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.platform.regioncache.region.CacheRegion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * The type Easy type init hook.
 */
public class EasyTypeInitHook implements EasyExtensionInitHook {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeInitHook.class);

    private static final String EASY_TYPE_JSON_FILENAME = "easytypes.json";

    private EasyTypeService easyTypeService;

    private CacheRegion typesystemCacheRegion;

    @Override
    public void beforeInit(EasyExtension easyExtension) {
        final var easyTypesJSONPath = Paths.get(easyExtension.getPath(), EASY_TYPE_JSON_FILENAME);

        if (!Files.exists(easyTypesJSONPath)) {
            return;
        }

        try {
            easyTypeService.createOrUpdateEasyTypes(easyTypesJSONPath.toString());
        } catch (Exception exception) {
            LOG.error("Error occurred while creating/updating easy types for easy extension {}",
                    easyExtension.getName(), exception);
            LOG.error("Error occurred while creating/updating easy types for easy extension {}.", easyExtension.getName());
        }
        typesystemCacheRegion.clearCache();
    }

    @Override
    public void afterInit(EasyExtension easyExtension) {
        LOG.debug("After init is not required for easy types.");
    }

    /**
     * Sets easy type service.
     *
     * @param easyTypeService the easy type service
     */
    public void setEasyTypeService(EasyTypeService easyTypeService) {
        this.easyTypeService = easyTypeService;
    }

    /**
     * Sets typesystem cache region.
     *
     * @param typesystemCacheRegion the typesystem cache region
     */
    public void setTypesystemCacheRegion(CacheRegion typesystemCacheRegion) {
        this.typesystemCacheRegion = typesystemCacheRegion;
    }
}

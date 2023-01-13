/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.hooks.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.helpers.EasyExtensionHelper;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionTaskHook;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.platform.regioncache.region.CacheRegion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * The type Easy type init hook.
 */
public class EasyExtensionEasyTypeTaskHook implements EasyExtensionTaskHook {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEasyTypeTaskHook.class);

    private static final String EASY_TYPE_JSON_FILENAME = "easytypes.json";

    private EasyTypeSystemService easyTypeSystemService;

    private CacheRegion typesystemCacheRegion;

    private EasyExtensionHelper easyExtensionHelper;

    @Override
    public EasyExtensionTaskResult before(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        final var easyTypesJSONPath = Paths.get(easyExtensionHelper.getInstallationDirectory(easyExtension),
                EASY_TYPE_JSON_FILENAME);
        if (Files.exists(easyTypesJSONPath)) {
            try {
                easyTypeSystemService.createOrUpdateEasyTypes(easyTypesJSONPath.toString());
            } catch (Exception exception) {
                LOG.error("Error occurred while creating/updating easy types for easy extension {}",
                        easyExtension.getName(), exception);
                LOG.error("Error occurred while creating/updating easy types for easy extension {}.", easyExtension.getName());
                return EasyExtensionTaskResult.ERROR;
            }
            typesystemCacheRegion.clearCache();
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    public EasyExtensionTaskResult after(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        LOG.debug("After init is not required for easy types.");
        return EasyExtensionTaskResult.SUCCESS;
    }

    /**
     * Sets easy type service.
     *
     * @param easyTypeSystemService the easy type service
     */
    public void setEasyTypeSystemService(EasyTypeSystemService easyTypeSystemService) {
        this.easyTypeSystemService = easyTypeSystemService;
    }

    /**
     * Sets typesystem cache region.
     *
     * @param typesystemCacheRegion the typesystem cache region
     */
    public void setTypesystemCacheRegion(CacheRegion typesystemCacheRegion) {
        this.typesystemCacheRegion = typesystemCacheRegion;
    }

    public void setEasyExtensionHelper(EasyExtensionHelper easyExtensionHelper) {
        this.easyExtensionHelper = easyExtensionHelper;
    }
}

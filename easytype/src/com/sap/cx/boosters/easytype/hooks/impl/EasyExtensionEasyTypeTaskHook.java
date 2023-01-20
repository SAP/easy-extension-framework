/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.hooks.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.extension.task.hook.EasyExtensionTaskHook;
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

    private EasyCoreHelper easyCoreHelper;

    @Override
    public EasyExtensionTaskResult before(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        LOG.info("Executing easy type update task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        final var easyTypesJSONPath = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension),
                EASY_TYPE_JSON_FILENAME);
        if (Files.exists(easyTypesJSONPath)) {
            LOG.info("No easy type configured for easy extension '{}' and repository '{}'. Skipping..",
                    easyExtension.getId(),
                    easyExtension.getRepoCode());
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
        LOG.info("Executed easy type update task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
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

    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}

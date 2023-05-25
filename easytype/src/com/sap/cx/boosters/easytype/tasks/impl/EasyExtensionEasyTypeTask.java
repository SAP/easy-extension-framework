/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.tasks.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.platform.regioncache.region.CacheRegion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * The type Easy type init task.
 */
public class EasyExtensionEasyTypeTask extends AbstractEasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEasyTypeTask.class);

    private static final String EASY_TYPE_JSON_FILENAME = "easytypes.json";

    private EasyTypeSystemService easyTypeSystemService;

    private CacheRegion typesystemCacheRegion;

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        LOG.info("Executing easy type update task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        final var easyTypesJSONPath = Paths.get(easyCoreHelper.getInstallationDirectory(easyExtension),
                EASY_TYPE_JSON_FILENAME);
        if (Files.exists(easyTypesJSONPath)) {
            try {
                LOG.info("Easy type(s) is/are configured for easy extension '{}' and repository '{}'. Processing..", easyExtension.getId(),  easyExtension.getRepoCode());
                if (!parameters.isStartup()) {
                    getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("Easy type(s) is/are configured for easy extension '%s' of repository '%s'. Skipping ...", easyExtension.getId(), easyExtension.getRepoCode()));
                }
                easyTypeSystemService.createOrUpdateEasyTypes(easyTypesJSONPath.toString());
                LOG.info("Processed easy type(s) for easy extension '{}' and repository '{}'. ", easyExtension.getId(), easyExtension.getRepoCode());
                if (!parameters.isStartup()) {
                    getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("Processed easy type(s) for easy extension '%s' of repository '%s'. Skipping ...", easyExtension.getId(), easyExtension.getRepoCode()));
                }
            } catch (Exception exception) {
                if (!parameters.isStartup()) {
                    getEasyEventLogger().logError(parameters.getLocalEventId(), getTask(), exception);
                }
                LOG.error("Error occurred while creating/updating easy types for easy extension {}",
                        easyExtension.getName(), exception);
                LOG.error("Error occurred while creating/updating easy types for easy extension {}.", easyExtension.getName());
                return EasyExtensionTaskResult.ERROR;
            }
            typesystemCacheRegion.clearCache();
        }else{
            LOG.info("No easy type configured for easy extension '{}' and repository '{}'. Skipping..",
                    easyExtension.getId(),
                    easyExtension.getRepoCode());
            if (!parameters.isStartup()) {
                getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("No easy type configured for easy extension '%s' of repository '%s'. Skipping ...", easyExtension.getId(), easyExtension.getRepoCode()));
            }
        }
        LOG.info("Executed easy type update task for easy extension '{}' and repository '{}'", easyExtension.getId(),
                easyExtension.getRepoCode());
        return EasyExtensionTaskResult.SUCCESS;
    }


    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return !parameters.isUninstall();
    }

    @Override
    protected EasyEventTask getTask() {
        return EasyEventTask.EASYEXTENSIONEASYTYPETASK;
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
}

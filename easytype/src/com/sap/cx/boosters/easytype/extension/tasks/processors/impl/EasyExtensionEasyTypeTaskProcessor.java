/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.platform.regioncache.region.CacheRegion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Paths;

import com.sap.cx.boosters.easytype.service.types.impl.EasyTypeSystemServiceImpl;

/**
 * The type Easy type init task.
 */
public class EasyExtensionEasyTypeTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEasyTypeTaskProcessor.class);

    private EasyTypeSystemService easyTypeSystemService;

    private CacheRegion typesystemCacheRegion;

    private boolean checkEasyTypesFile = true;

    @Override
    public void processTask(EasyExtensionTaskModel task) {

        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing easy type update task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

        // src/main/groovy -> src/main/resources
        final var easyTypesJSONPath = Paths.get(getExtensionDirectory(task), getGroovyResourcePath(task), EasyTypeSystemServiceImpl.EASY_TYPE_JSON_FILENAME);

        if (!checkEasyTypesFile || (checkEasyTypesFile && Files.exists(easyTypesJSONPath))) {

            try {

                LOG.info("Easy type(s) is/are configured for easy extension '{}' and repository '{}'. Processing..", extension.getId(), repository.getCode());
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Easy type(s) is/are configured for easy extension '%s' of repository '%s'. Processing..", extension.getId(), repository.getCode()));

                easyTypeSystemService.createOrUpdateEasyTypes(getExtensionDirectory(task));

                LOG.info("Processed easy type(s) for easy extension '{}' and repository '{}'. ", extension.getId(), repository.getCode());
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Processed easy type(s) for easy extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));

            } catch (Exception exception) {
                getEasyLogger().logError(task.getLocalEvent(), task.getType(), exception);
                LOG.error("Error occurred while creating/updating easy types for easy extension {}",
                        extension.getName(), exception);
                LOG.error("Error occurred while creating/updating easy types for easy extension {}.", extension.getName());
            }
            typesystemCacheRegion.clearCache();

        } else {
             LOG.info("No easy type configured for easy extension '{}' and repository '{}'. Skipping..", extension.getId(), repository.getCode());
             getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("No easy type configured for easy extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
        }

        LOG.info("Executed easy type update task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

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

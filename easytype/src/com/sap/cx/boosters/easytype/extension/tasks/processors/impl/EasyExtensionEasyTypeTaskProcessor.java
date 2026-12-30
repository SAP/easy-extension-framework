/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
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
import java.util.List;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.EASY_TYPE_JSON_FILENAME;

/**
 * The type Easy type init task.
 */
public class EasyExtensionEasyTypeTaskProcessor extends AbstractEasyExtensionTaskProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionEasyTypeTaskProcessor.class);

    private EasyTypeSystemService easyTypeSystemService;

    private CacheRegion typesystemCacheRegion;

    private List<CacheRegion> cacheRegions = List.of();

    @Override
    public void processTask(EasyExtensionTaskModel task) {

        EasyExtensionModel extension = getExtension(task);
        EasyRepositoryModel repository = getRepository(task);
        LOG.info("Executing easy type update task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

        // src/main/groovy -> src/main/resources
        final var easyTypesJSONPath = Paths.get(getExtensionDirectory(task), getGroovyResourcePath(task), EASY_TYPE_JSON_FILENAME);

        if (Files.exists(easyTypesJSONPath)) {

            try {

                LOG.info("Easy type(s) is/are configured for easy extension '{}' and repository '{}'. Processing..", extension.getId(), repository.getCode());
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Easy type(s) is/are configured for easy extension '%s' of repository '%s'. Processing..", extension.getId(), repository.getCode()));

                easyTypeSystemService.createOrUpdateEasyTypes(easyTypesJSONPath);

                LOG.info("Processed easy type(s) for easy extension '{}' and repository '{}'. ", extension.getId(), repository.getCode());
                getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Processed easy type(s) for easy extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));

            } catch (Exception exception) {
                LOG.error("Error occurred while creating/updating easy types for easy extension {}.", extension.getName());
                // The task must fail, it is logged there
                throw new EasyExtensionTaskProcessingException(exception.getMessage(), exception);
            } finally {
                typesystemCacheRegion.clearCache();
                // Items in the cache do not have a new attribute, and reading it from them fails. Each node has its own cache.
                cacheRegions.forEach(CacheRegion::clearCache);
            }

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

    /**
     * Sets the regions with the items and the results of queries.
     *
     * @param cacheRegions the cache regions
     */
    public void setCacheRegions(final List<CacheRegion> cacheRegions) {
        this.cacheRegions = cacheRegions;
    }

}

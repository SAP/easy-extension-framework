/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.extension.tasks.processors.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.platform.regioncache.region.CacheRegion;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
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

        if (getEventType(task) == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            removeUnusedTypes(task, easyTypesJSONPath, null);
            return;
        }
        if (getEventType(task) == EasyEventTypeEnum.INSTALL_EXTENSION && BooleanUtils.isTrue(extension.getInstalled())) {
            removeUnusedTypes(task, getInstalledTypes(task), easyTypesJSONPath);
        }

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
                forgetOldAttributes(easyTypesJSONPath);
            }

        } else {
             LOG.info("No easy type configured for easy extension '{}' and repository '{}'. Skipping..", extension.getId(), repository.getCode());
             getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("No easy type configured for easy extension '%s' of repository '%s'. Skipping ...", extension.getId(), repository.getCode()));
        }

        LOG.info("Executed easy type update task for easy extension '{}' and repository '{}'", extension.getId(), repository.getCode());

    }

    /**
     * The types are created before the beans. If the beans then fail, the handlers of new dynamic attributes do not exist.
     */
    @Override
    public void undo(final EasyExtensionTaskModel task) {
        final EasyExtensionModel extension = getExtension(task);
        // Another node can have finished the installation, then this version is the installed one
        getModelService().refresh(extension);
        final Path failed = Paths.get(getExtensionDirectory(task), getGroovyResourcePath(task), EASY_TYPE_JSON_FILENAME);
        final Path installed = BooleanUtils.isTrue(extension.getInstalled()) ? getInstalledTypes(task) : null;
        removeUnusedTypes(task, failed, installed);
        if (installed != null && Files.exists(installed)) {
            try {
                easyTypeSystemService.createOrUpdateEasyTypes(installed);
            } finally {
                forgetOldAttributes(installed);
            }
        }
    }

    private Path getInstalledTypes(final EasyExtensionTaskModel task) {
        return Paths.get(getEasyHelper().getInstallationDirectory(getExtension(task)), getGroovyResourcePath(task), EASY_TYPE_JSON_FILENAME);
    }

    /**
     * The handler of a dynamic attribute is a bean of the extension. It does not exist any more after the next restart, and
     * then no item of the type could be created, for example no cart. A relation could remove or require items of types that
     * the extension does not manage any more.
     */
    private void removeUnusedTypes(final EasyExtensionTaskModel task, final Path installed, final Path next) {
        if (!Files.exists(installed)) {
            return;
        }
        getEasyLogger().logMessage(task.getLocalEvent(), task.getType(), String.format("Removing the dynamic attributes and one-to-many relations that easy extension '%s' does not use any more ...", getExtension(task).getId()));
        try {
            easyTypeSystemService.removeUnusedRelations(installed, next);
            easyTypeSystemService.removeUnusedDynamicAttributes(installed, next);
        } finally {
            forgetOldAttributes(installed);
        }
    }

    private void forgetOldAttributes(final Path easyTypesJSONPath) {
        typesystemCacheRegion.clearCache();
        // Items in the cache do not have a new attribute, and reading it from them fails. Each node has its own cache.
        cacheRegions.forEach(CacheRegion::clearCache);
        easyTypeSystemService.refreshAttributes(easyTypesJSONPath);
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

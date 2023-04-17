/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.common;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.extension.task.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The implementation of {@link com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask} to update the
 * installation status and installed version information after extension's installation/uninstallation.
 */
public class EasyExtensionVersionUpdateTask extends AbstractEasyExtensionTask {

    /**
     * The logger instance for {@link EasyExtensionVersionUpdateTask}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionVersionUpdateTask.class);

    /**
     * The instance of {@link ModelService}
     */
    private ModelService modelService;

    /**
     * The instance of {@link GenericDao} for {@link EasyExtensionModel}
     */
    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Override
    protected EasyExtensionTaskResult performTask(EasyExtension extension, EasyExtensionActionParameters params) {
        LOG.info("Executing version update task for easy extension '{}' and repository '{}'", extension.getId(),
                extension.getRepoCode());
        try {
            if (params.isUninstall()) {
                // From Uninstall process
                EasyExtensionModel model = getExtensionModel(extension);
                model.setInstalled(false);
                modelService.save(model);
            } else {
                // Installation Process
                if (!params.isStartup() && !params.isReinstall()) {
                    EasyExtensionModel model = getExtensionModel(extension);
                    // Install/Upgrade extension scenario
                    model.setInstalledVersion(extension.getAvailableVersion());
                    model.setInstalledVersionHash(easyCoreHelper.getHashForDirectory(easyCoreHelper.getAvailableVersionDirectory(extension)));
                    modelService.save(model);
                } else {
                    // Reload extension scenario
                    LOG.debug("Version update is not required for extension reloading.");
                }
            }
            LOG.info("Executed version update task for easy extension '{}' and repository '{}'", extension.getId(),
                    extension.getRepoCode());
            return EasyExtensionTaskResult.SUCCESS;
        }catch (IOException | NoSuchAlgorithmException exception){
            LOG.error("Couldn't update extension version information.", exception);
            return EasyExtensionTaskResult.ERROR;
        }
    }

    @Override
    protected boolean canHandle(EasyExtensionActionParameters parameters) {
        return !parameters.isStartup() && !parameters.isReinstall();
    }

    /**
     * Retrieves the mode instance form the database for the easy extension domain instance
     *
     * @param extension the domain instance of {@link EasyExtension}
     *
     * @return the mode instance from the database
     */
    private EasyExtensionModel getExtensionModel(EasyExtension extension) {
        EasyRepositoryModel repository =
                repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE,
                        extension.getRepoCode())).get(0);
        Map<String, Object> searchParameters = new HashMap<>();
        searchParameters.put(EasyExtensionModel.ID, extension.getId());
        searchParameters.put(EasyExtensionModel.REPOSITORY, repository);
        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(searchParameters);
        return extensions.get(0);
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets easy extension generic dao.
     *
     * @param easyExtensionGenericDao the easy extension generic dao
     */
    public void setEasyExtensionGenericDao(GenericDao<EasyExtensionModel> easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

}

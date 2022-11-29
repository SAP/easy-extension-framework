/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.eventlogs.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionInitHook;
import com.sap.cx.boosters.easy.core.tasks.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The type Easy extension installer.
 */
public class EasyExtensionInstallerImpl implements EasyExtensionInstaller {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionInstallerImpl.class);

    private List<EasyExtensionInitHook> initHooks;

    private List<EasyExtensionTask> easyExtensionInstallationTasks;

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    private GenericDao<RepositoryModel> repositoryGenericDao;

    private EasyEventLogger easyEventLogger;

    @Override
    public void loadEasyExtension(String repositoryCode, String extensionId,
                                  EasyExtensionReloadParameters reloadParameters) {
        this.loadEasyExtension(getEasyExtension(repositoryCode, extensionId), reloadParameters);

    }

    @Override
    public void loadEasyExtension(EasyExtension easyExtension, EasyExtensionReloadParameters reloadParameters) {
        LOG.info("Loading Easy Extension {}", easyExtension.getName());
        final var start = Instant.now();
        try {

            beforeInitExtension(easyExtension);
            for (EasyExtensionTask task : easyExtensionInstallationTasks) {
                task.perform(easyExtension, reloadParameters);
            }
            afterInitExtension(easyExtension);
        } catch (final EasyCoreException exception) {
            LOG.error("Error initializing Easy Extension {}", easyExtension.getName(), exception);
        }

        final Instant end = Instant.now();
        final Duration timeElapsed = Duration.between(start, end);
        LOG.info("Easy Extension {} loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
    }

    private EasyExtension getEasyExtension(String repositoryCode, String extensionId) {
        ServicesUtil.validateParameterNotNullStandardMessage("repositoryCode", repositoryCode);
        ServicesUtil.validateParameterNotNullStandardMessage("extensionId", extensionId);
        Map<String, Object> params = new HashMap<>();
        params.put(RepositoryModel.CODE, repositoryCode);
        List<RepositoryModel> repositories = repositoryGenericDao.find(params);
        ServicesUtil.validateIfSingleResult(repositories, String.format("Repository with code '%s' not found",
                        repositoryCode),
                String.format("More than one(%s) repositories found with code '%s'", repositories.size(), repositoryCode));
        params = new HashMap<>();
        params.put(EasyExtensionModel.ID, extensionId);
        params.put(EasyExtensionModel.REPOSITORY, repositories.get(0));
        List<EasyExtensionModel> easyExtensions = easyExtensionGenericDao.find(params);
        ServicesUtil.validateIfSingleResult(repositories, String.format("Extension with id '%s' not found",
                        extensionId),
                String.format("More than one(%s) extensions found with id '%s'", easyExtensions.size(),
                        extensionId));
        return convert(easyExtensions.get(0));
    }

    private EasyExtension convert(EasyExtensionModel model) {
        return EasyExtension.instance().withId(model.getId()).withName(model.getName())
                .withDescription(model.getDescription()).withInit(model.getInit()).withPath(model.getPath())
                .withGroovyMainPath(model.getGroovyMainPath()).withGroovyTestPath(model.getGroovyTestPath())
                .withIcon(model.getIcon()).withVersion(model.getVersion());
    }

    private void beforeInitExtension(EasyExtension easyExtension) {
        initHooks.forEach(hook -> hook.beforeInit(easyExtension));
    }

    private void afterInitExtension(EasyExtension easyExtension) {
        initHooks.forEach(hook -> hook.afterInit(easyExtension));
    }

    @Override
    public void uninstallEasyExtension(String repositoryCode, String extensionId) {
        throw new UnsupportedOperationException("Feature not supported yet");
    }

    @Override
    public void uninstallEasyExtension(EasyExtension easyExtension) {
        throw new UnsupportedOperationException("Feature not supported yet");
    }

    /**
     * Sets init hooks.
     *
     * @param initHooks the init hooks
     */
    public void setInitHooks(List<EasyExtensionInitHook> initHooks) {
        this.initHooks = initHooks;
    }

    /**
     * Sets easy extension installation tasks.
     *
     * @param easyExtensionInstallationTasks the easy extension installation tasks
     */
    public void setEasyExtensionInstallationTasks(List<EasyExtensionTask> easyExtensionInstallationTasks) {
        this.easyExtensionInstallationTasks = easyExtensionInstallationTasks;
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
    public void setRepositoryGenericDao(GenericDao<RepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }
}

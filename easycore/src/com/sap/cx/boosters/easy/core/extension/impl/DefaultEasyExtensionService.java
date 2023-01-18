/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.stream.Stream;

/**
 * The default implementation of{@link EasyExtensionService}
 */
public class DefaultEasyExtensionService implements EasyExtensionService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);

    private ConfigurationService configurationService;

    private EasyExtensionInstaller extensionInstaller;

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Override
    public synchronized void installExtensions(List<EasyExtension> extensions,
                                               final EasyExtensionActionParameters parameters) {
        if (easyEnabled()) {
            LOG.info("Reloading Easy Extensions...");
            int parallelism = ForkJoinPool.getCommonPoolParallelism();
            final var sParallelism = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM);
            if (StringUtils.isNotEmpty(sParallelism)) {
                parallelism = Integer.parseInt(sParallelism);
            }
            final var reloadEasyExtensionsThreadPool = new ForkJoinPool(parallelism, this::getWorkerThread, null, false);
            try (Stream<EasyExtension> easyExtensionsStream = extensions.parallelStream()) {
                final Tenant currentTenant = Registry.getCurrentTenant();
                reloadEasyExtensionsThreadPool.submit(() -> easyExtensionsStream.filter(EasyExtension::isInstalled)
                        .forEach(easyExtension -> this.installInLocalThread(currentTenant, easyExtension, parameters)));
            } finally {
                reloadEasyExtensionsThreadPool.shutdown();
            }
        }
    }

    @Override
    public void installExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters) throws EasyCoreException {
        this.installExtension(this.getExtensionByRepositoryCodeAndExtensionId(repoCode, extensionId), parameters);
    }

    @Override
    public void installExtension(EasyExtension extension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        extensionInstaller.install(extension, parameters);
    }

    @Override
    public void uninstallExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters) throws EasyCoreException {
        this.uninstallExtension(this.getExtensionByRepositoryCodeAndExtensionId(repoCode, extensionId), parameters);
    }

    @Override
    public void uninstallExtension(EasyExtension extension, EasyExtensionActionParameters parameters) throws EasyCoreException {
        extensionInstaller.uninstall(extension, parameters);
    }

    @Override
    public EasyExtension getExtensionByRepositoryCodeAndExtensionId(String repoCode, String extensionId) throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, repoCode));
        ServicesUtil.validateIfSingleResult(repositories, String.format("No repository found with code '%s'",
                repoCode), String.format("Multiple repositories found with code '%s'", repoCode));
        Map<String, Object> parameters = new HashMap<>();
        parameters.put(EasyExtensionModel.REPOSITORY, repositories.get(0));
        parameters.put(EasyExtensionModel.ID, extensionId);
        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(parameters);
        ServicesUtil.validateIfSingleResult(extensions, String.format("No easy extension found with id '%s' in " +
                        "repository '%s'", extensionId, repoCode), String.format("Multiple extensions found with code" +
                "'%s' in repository '%s'", extensionId, repoCode));
        return extensionModelToEntityConverter.convert(extensions.get(0));
    }


    private void installInLocalThread(final Tenant tenant, final EasyExtension easyExtension,
                                      final EasyExtensionActionParameters reloadParameters) {
        //As the method runs on its own thread, we need to activate the tenant first
        Registry.setCurrentTenant(tenant);
        JaloSession.getCurrentSession().activate();
        try {
            extensionInstaller.install(easyExtension, reloadParameters);
        } catch (EasyCoreException exception) {
            LOG.info("Error occurred while loading easy extension '{}'", easyExtension.getId(), exception);
        } finally {
            JaloSession.deactivate();
            JaloSession.getCurrentSession().close();
            Registry.unsetCurrentTenant();
        }
    }

    /**
     * Gets configuration service.
     *
     * @return the configurationService
     */
    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configurationService to set
     */
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }


    private EasyForkJoinWorkerThread getWorkerThread(ForkJoinPool pool) {
        var workerThread = new EasyForkJoinWorkerThread(pool);
        workerThread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
        return workerThread;
    }

    /**
     * Easy enabled boolean.
     *
     * @return the boolean
     */
    protected boolean easyEnabled() {
        return configurationService.getConfiguration().getBoolean("easy.enabled", true);
    }

    public void setEasyExtensionGenericDao(GenericDao<EasyExtensionModel> easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    public GenericDao<EasyExtensionModel> getEasyExtensionGenericDao() {
        return easyExtensionGenericDao;
    }

    public void setExtensionModelToEntityConverter(Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter) {
        this.extensionModelToEntityConverter = extensionModelToEntityConverter;
    }

    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    private static class EasyForkJoinWorkerThread extends ForkJoinWorkerThread {
        /**
         * Instantiates a new Easy fork join worker thread.
         *
         * @param pool the pool
         */
        EasyForkJoinWorkerThread(final ForkJoinPool pool) {
            super(pool);
        }
    }

    /**
     * Sets extension installer.
     *
     * @param extensionInstaller the extension installer
     */
    public void setExtensionInstaller(EasyExtensionInstaller extensionInstaller) {
        this.extensionInstaller = extensionInstaller;
    }

}

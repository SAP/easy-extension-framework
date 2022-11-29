/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.Repository;
import com.sap.cx.boosters.easy.core.eventlogs.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.eventlogs.data.EventLogMessage;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogContext;
import com.sap.cx.boosters.easycore.eventlogs.enums.EasyEventLogType;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.model.ModelService;
import groovy.json.JsonSlurper;
import org.apache.commons.lang3.StringUtils;
import org.apache.groovy.json.internal.LazyMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_JSON_FILENAME;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.OBJECTS;

/**
 * The default implementation of{@link EasyExtensionService}
 */
public class DefaultEasyExtensionService implements EasyExtensionService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);

    private EasyGitService easyGitService;

    private ConfigurationService configurationService;

    private DefaultGenericDao<RepositoryModel> repositoryGenericDao;

    private ModelService modelService;

    private EasyEventLogger easyEventLogger;

    private KeyGenerator easyExtensionDeploymentIdGenerator;

    private EasyExtensionInstaller extensionInstaller;

    private Converter<RepositoryModel, Repository> repositoryModelToEntityConverter;

    @Override
    public boolean loadEasyExtensionsAtStartup() {
        return ServicelayerUtils.isSystemInitialized() && configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED, true);
    }

    @Override
    public void reloadEasyExtensions(final String repoCode, final String globalDeploymentId) throws EasyCoreException {
        this.reloadEasyExtensions(false, repoCode, globalDeploymentId);
    }

    @Override
    public void reloadEasyExtensions(final boolean pullRepo, final String repoCode, final String globalDeploymentId) throws EasyCoreException {
        this.reloadEasyExtensions(EasyExtensionReloadParameters.instance().withPullRepositoryEnabled(pullRepo).withInitPropertiesEnabled(true)
                        .withLoadBeansEnabled(true).withInitScriptEnabled(true).withInitImpexEnabled(true), repoCode,
                globalDeploymentId);
    }

    @Override
    public synchronized void reloadEasyExtensions(final EasyExtensionReloadParameters reloadParameters, final String repoCode,
                                                  final String globalDeploymentId) throws EasyCoreException {
        if (easyEnabled()) {
            var deploymentId = easyExtensionDeploymentIdGenerator.generate().toString();

            LOG.info("Reloading Easy Extensions...");
            final RepositoryModel repo = getRepositoryByCode(repoCode);
            Objects.requireNonNull(repo, String.format("repository with code %s is not found", repoCode));
            if (reloadParameters.isPullRepositoryEnabled()) {
                LOG.info("Pulling Easy repository...");
                final GIT_STATUS gitResult = easyGitService.pullRepo(repo);
                if (!GIT_STATUS.DONE.equals(gitResult)) {
                    throw new EasyCoreException(gitResult.name());
                }
            }
            if (existsRepoLocation(repo)) {

                if (easyEventLogger.shouldLog()) {
                    EventLogMessage logMessage = new EventLogMessage();
                    logMessage.setLocalEventId(deploymentId);
                    logMessage.setGlobalEventId(globalDeploymentId);
                    logMessage.setContextIdentifier(repoCode);
                    logMessage.setMessage("Installation triggered for all easy extensions.");
                    easyEventLogger.logEvent(EasyEventLogContext.REPOSITORY, EasyEventLogType.START, logMessage);
                }
                executeReload(reloadParameters, repo, deploymentId);
                LOG.info("Easy Extensions reloaded");
            } else {
                throw new EasyCoreException("No repository found at the configured repository location.");
            }
        } else {
            throw new EasyCoreException("Easy is disabled. Cannot reload easy extensions!!!");
        }
    }

    private void executeReload(final EasyExtensionReloadParameters reloadParameters,
                               RepositoryModel repository, String deploymentId) throws EasyCoreException {
        int parallelism = ForkJoinPool.getCommonPoolParallelism();
        final var sParallelism = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM);
        if (StringUtils.isNotEmpty(sParallelism)) {
            parallelism = Integer.parseInt(sParallelism);
        }
        final var reloadEasyExtensionsThreadPool = new ForkJoinPool(parallelism, this::getWorkerThread, null, false);
        List<EasyExtension> easyExtensions = this.parseEasyExtensions(repository);
        try (Stream<EasyExtension> easyExtensionsStream = easyExtensions.parallelStream()) {
            final Tenant currentTenant = Registry.getCurrentTenant();
            reloadEasyExtensionsThreadPool.submit(() -> easyExtensionsStream.forEach(easyExtension -> this.loadEasyExtension(currentTenant, easyExtension, reloadParameters, deploymentId)));
            this.updateRepository(repository, easyExtensions);
        } finally {
            reloadEasyExtensionsThreadPool.shutdown();
        }
    }

    private List<EasyExtension> parseEasyExtensions(final RepositoryModel repository) throws EasyCoreException {
        try (Stream<Path> paths = Files.list(Paths.get(repository.getLocation()))) {
            return paths.filter(Files::isDirectory).map(Path::toFile).filter(this::isEasyExtension).map(this::parseEasyExtension).collect(Collectors.toList());
        } catch (IOException exception) {
            throw new EasyCoreException("Unable to list easy extensions...", exception);
        }
    }

    private boolean isEasyExtension(File easyExtensionDir) {
        if (easyExtensionDir.isHidden() || OBJECTS.equals(easyExtensionDir.getName())) {
            return false;
        }

        final var easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
        if (easyExtensionJsonFile.exists() && easyExtensionJsonFile.isFile()) {
            return true;
        }
        LOG.info("File 'easy.json' is missing in directory '{}'. Ignoring it.", easyExtensionDir.getName());
        return false;
    }

    private EasyExtension parseEasyExtension(File easyExtensionDir) {
        final LazyMap easyJsonMap = (LazyMap) new JsonSlurper().parse(new File(easyExtensionDir, EASY_JSON_FILENAME));

        return EasyExtension.instance().withId((String) easyJsonMap.get("id"))
                .withVersion((String) easyJsonMap.get("version")).withName((String) easyJsonMap.get("name"))
                .withIcon((String) easyJsonMap.get("icon"))
                .withDescription((String) easyJsonMap.get("description")).withPath(easyExtensionDir.getAbsolutePath())
                .withInit((String) easyJsonMap.get("init")).withGroovyMainPath((String) easyJsonMap.get("groovy_main_path"))
                .withGroovyTestPath((String) easyJsonMap.get("groovy_test_path"));

    }

    private void loadEasyExtension(final Tenant tenant, final EasyExtension easyExtension,
                                   final EasyExtensionReloadParameters reloadParameters, String deploymentId) {
        //As the method runs on its own thread, we need to activate the tenant first
        Registry.setCurrentTenant(tenant);
        JaloSession.getCurrentSession().activate();
        try {
            extensionInstaller.loadEasyExtension(easyExtension, reloadParameters);
        } catch (EasyCoreException exception) {
            LOG.info("Error occurred while loading easy extension '{}'", easyExtension.getId(), exception);
        } finally {
            JaloSession.deactivate();
            JaloSession.getCurrentSession().close();
            Registry.unsetCurrentTenant();
        }
    }

    private boolean existsRepoLocation(final RepositoryModel repo) {
        final Path location = Paths.get(repo.getLocation());
        try (var pathContentsStream = Files.list(location)) {
            return pathContentsStream.count() > 0;
        } catch (IOException exception) {
            return false;
        }
    }

    /**
     * Updates DB with all new detected {@link EasyExtensionModel} in repository folder.
     */
    private void updateRepository(final RepositoryModel repo, final List<EasyExtension> exList) {
        final Set<EasyExtensionModel> extSet = repo.getExtensions();
        if (!extSet.isEmpty()) {
            modelService.removeAll(extSet);
        }
        final Set<EasyExtensionModel> mExSet = exList.stream().map(e -> {
            final EasyExtensionModel em = modelService.create(EasyExtensionModel.class);
            em.setId(e.getId());
            em.setVersion(e.getVersion());
            em.setName(e.getName());
            em.setIcon(e.getIcon());
            em.setDescription(e.getDescription());
            em.setPath(e.getPath());
            em.setInit(e.getInit());
            em.setIcon(e.getIcon());
            em.setDescription(e.getDescription());
            em.setGroovyMainPath(e.getGroovyMainPath());
            em.setGroovyTestPath(e.getGroovyTestPath());
            em.setRepository(repo);
            return em;
        }).collect(Collectors.toSet());

        modelService.saveAll(mExSet);
        repo.setExtensions(mExSet);
        modelService.save(repo);
    }

    /**
     * Gets easy git service.
     *
     * @return the easyGitService
     */
    public EasyGitService getEasyGitService() {
        return easyGitService;
    }

    /**
     * Sets easy git service.
     *
     * @param easyGitService the easyGitService to set
     */
    public void setEasyGitService(final EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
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

    @Override
    public List<Repository> getRepositories() {
        final List<RepositoryModel> repositories = this.repositoryGenericDao.find();
        return repositories.stream().map(model -> repositoryModelToEntityConverter.convert(model)).filter(Objects::nonNull)
                .sorted(Comparator.comparing(Repository::getCode)).collect(Collectors.toList());
    }


    private EasyForkJoinWorkerThread getWorkerThread(ForkJoinPool pool) {
        var workerThread = new EasyForkJoinWorkerThread(pool);
        workerThread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
        return workerThread;
    }

    /**
     * Sets easy extension deployment id generator.
     *
     * @param easyExtensionDeploymentIdGenerator the easy extension deployment id generator
     */
    public void setEasyExtensionDeploymentIdGenerator(KeyGenerator easyExtensionDeploymentIdGenerator) {
        this.easyExtensionDeploymentIdGenerator = easyExtensionDeploymentIdGenerator;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(DefaultGenericDao<RepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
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
     * Sets extension installer.
     *
     * @param extensionInstaller the extension installer
     */
    public void setExtensionInstaller(EasyExtensionInstaller extensionInstaller) {
        this.extensionInstaller = extensionInstaller;
    }

    /**
     * Sets easy event logger.
     *
     * @param easyEventLogger the easy event logger
     */
    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }

    /**
     * Sets repository model to entity converter.
     *
     * @param repositoryModelToEntityConverter the repository model to entity converter
     */
    public void setRepositoryModelToEntityConverter(Converter<RepositoryModel, Repository> repositoryModelToEntityConverter) {
        this.repositoryModelToEntityConverter = repositoryModelToEntityConverter;
    }

    /**
     * Easy enabled boolean.
     *
     * @return the boolean
     */
    protected boolean easyEnabled() {
        return configurationService.getConfiguration().getBoolean("easy.enabled", true);
    }

    @Override
    public void updateRepository(final String code) throws EasyCoreException {
        final RepositoryModel repository = getRepositoryByCode(code);
        GIT_STATUS result = easyGitService.pullRepo(repository);
        if (GIT_STATUS.DONE.equals(result)) {
            List<EasyExtension> easyExtensions = this.parseEasyExtensions(repository);
            this.updateRepository(repository, easyExtensions);
        }
    }

    /**
     * wrapping boilerplate check for repo code in method.
     *
     * @param code the code
     *
     * @return the repository by code
     */
    protected RepositoryModel getRepositoryByCode(final String code) {
        final List<RepositoryModel> repoList = repositoryGenericDao.find(Map.of(RepositoryModel.CODE, code));
        final Optional<RepositoryModel> r = repoList.stream().findFirst();
        if (r.isEmpty()) {
            throw new NoSuchElementException(String.format("repository with code: %s does not exist", code));
        }
        return r.get();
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

}

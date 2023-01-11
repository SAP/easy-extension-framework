/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import de.hybris.platform.servicelayer.model.ModelService;
import groovy.json.JsonSlurper;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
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

    private DefaultGenericDao<EasyRepositoryModel> repositoryGenericDao;

    private ModelService modelService;

    private EasyExtensionInstaller extensionInstaller;

    private Converter<EasyRepositoryModel, EasyRepository> repositoryModelToEntityConverter;

    @Override
    public boolean loadEasyExtensionsAtStartup() {
        return ServicelayerUtils.isSystemInitialized() && configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED, true);
    }

    @Override
    public void reloadEasyExtensions(final String repoCode, final String globalDeploymentId, String userId) throws EasyCoreException {
        this.reloadEasyExtensions(false, repoCode, globalDeploymentId, userId);
    }

    @Override
    public void reloadEasyExtensions(final boolean pullRepo, final String repoCode, final String globalDeploymentId, String userId) throws EasyCoreException {
        this.reloadEasyExtensions(EasyExtensionActionParameters.instance().withPullRepositoryEnabled(pullRepo).withInitPropertiesEnabled(true)
                .withLoadBeansEnabled(true).withInitScriptEnabled(true).withInitImpexEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(userId), repoCode);
    }

    @Override
    public synchronized void reloadEasyExtensions(final EasyExtensionActionParameters reloadParameters, final String repoCode) throws EasyCoreException {
        if (easyEnabled()) {
            LOG.info("Reloading Easy Extensions...");
            final EasyRepositoryModel repo = getRepositoryByCode(repoCode);
            Objects.requireNonNull(repo, String.format("repository with code %s is not found", repoCode));
            executeReload(reloadParameters, repo);
        } else {
            throw new EasyCoreException("Easy is disabled. Cannot reload easy extensions!!!");
        }
    }

    private void executeReload(final EasyExtensionActionParameters reloadParameters,
                               final EasyRepositoryModel repository) {
        int parallelism = ForkJoinPool.getCommonPoolParallelism();
        final var sParallelism = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM);
        if (StringUtils.isNotEmpty(sParallelism)) {
            parallelism = Integer.parseInt(sParallelism);
        }
        final var reloadEasyExtensionsThreadPool = new ForkJoinPool(parallelism, this::getWorkerThread, null, false);
        EasyRepository easyRepository = repositoryModelToEntityConverter.convert(repository);
        if (null != easyRepository) {
            List<EasyExtension> easyExtensions = easyRepository.getExtensions();
            try (Stream<EasyExtension> easyExtensionsStream = easyExtensions.parallelStream()) {
                final Tenant currentTenant = Registry.getCurrentTenant();
                reloadEasyExtensionsThreadPool.submit(() -> easyExtensionsStream.filter(EasyExtension::isInstalled)
                        .forEach(easyExtension -> this.loadEasyExtension(currentTenant, easyExtension, reloadParameters)));
                this.updateRepository(repository, easyExtensions);
            } finally {
                reloadEasyExtensionsThreadPool.shutdown();
            }
        }
    }

    private List<EasyExtension> parseEasyExtensions(final EasyRepositoryModel repository) throws EasyCoreException {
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
                .withAvailableVersion((String) easyJsonMap.get("version")).withName((String) easyJsonMap.get("name"))
                .withIcon((String) easyJsonMap.get("icon"))
                .withDescription((String) easyJsonMap.get("description")).withPath(easyExtensionDir.getAbsolutePath())
                .withInit((String) easyJsonMap.get("init")).withGroovyMainPath((String) easyJsonMap.get("groovy_main_path"))
                .withGroovyTestPath((String) easyJsonMap.get("groovy_test_path"));

    }

    private void loadEasyExtension(final Tenant tenant, final EasyExtension easyExtension,
                                   final EasyExtensionActionParameters reloadParameters) {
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

    /**
     * Updates DB with all new detected {@link EasyExtensionModel} in repository folder.
     */
    private void updateRepository(final EasyRepositoryModel repo, final List<EasyExtension> exList) {
        Set<Pair<EasyExtension, EasyExtensionModel>> extensionDomainToModelPairs = mapExtensionDomain(repo.getExtensions(), exList);
        Set<EasyExtensionModel> mExSet = extensionDomainToModelPairs.stream().map(pair -> {
            EasyExtensionModel model = pair.getValue();
            EasyExtension domain = pair.getKey();
            if (null == model) {
                model = modelService.create(EasyExtensionModel.class);
            }
            model.setId(domain.getId());
            model.setAvailableVersion(getExtensionVersion(repo, domain.getAvailableVersion()));
            model.setName(domain.getName());
            model.setIcon(domain.getIcon());
            model.setDescription(domain.getDescription());
            model.setPath(domain.getPath());
            model.setInit(domain.getInit());
            model.setIcon(domain.getIcon());
            model.setDescription(domain.getDescription());
            model.setGroovyMainPath(domain.getGroovyMainPath());
            model.setGroovyTestPath(domain.getGroovyTestPath());
            model.setRepository(repo);
            return model;
        }).collect(Collectors.toSet());

        modelService.saveAll(mExSet);
    }

    private String getExtensionVersion(final EasyRepositoryModel repo, final String availableVersion) {
        if (repo instanceof EasyGitRepositoryModel) {
            return String.format("%s@%s", easyGitService.getCommitId(repo.getLocation()), availableVersion);
        } else {
            return availableVersion;
        }
    }

    private Set<Pair<EasyExtension, EasyExtensionModel>> mapExtensionDomain(Set<EasyExtensionModel> extensions, List<EasyExtension> exList) {
        return exList.stream().map(domain -> Pair.of(domain,
                extensions.stream().filter(model -> StringUtils.equals(model.getId(), domain.getId())).findFirst().orElse(null))).collect(Collectors.toSet());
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
    public List<EasyRepository> getRepositories() {
        final List<EasyRepositoryModel> repositories = this.repositoryGenericDao.find();
        return repositories.stream().map(model -> repositoryModelToEntityConverter.convert(model)).filter(Objects::nonNull)
                .sorted(Comparator.comparing(EasyRepository::getCode)).collect(Collectors.toList());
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

    @Override
    public void updateRepository(final String code) throws EasyCoreException {
        final EasyRepositoryModel repository = getRepositoryByCode(code);
        if (repository instanceof EasyGitRepositoryModel) {
            GIT_STATUS result = easyGitService.pullRepo((EasyGitRepositoryModel) repository);
            if (GIT_STATUS.DONE.equals(result)) {
                List<EasyExtension> easyExtensions = this.parseEasyExtensions(repository);
                this.updateRepository(repository, easyExtensions);
            }
        }
    }

    /**
     * wrapping boilerplate check for repo code in method.
     *
     * @param code the code
     *
     * @return the repository by code
     */
    protected EasyRepositoryModel getRepositoryByCode(final String code) {
        final List<EasyRepositoryModel> repoList = repositoryGenericDao.find(Map.of(EasyGitRepositoryModel.CODE, code));
        final Optional<EasyRepositoryModel> r = repoList.stream().findFirst();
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

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(DefaultGenericDao<EasyRepositoryModel> repositoryGenericDao) {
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
     * Sets repository model to entity converter.
     *
     * @param repositoryModelToEntityConverter the repository model to entity converter
     */
    public void setRepositoryModelToEntityConverter(Converter<EasyRepositoryModel, EasyRepository> repositoryModelToEntityConverter) {
        this.repositoryModelToEntityConverter = repositoryModelToEntityConverter;
    }

}

/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.domain.Repository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.EasyImportService;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtRedeploymentHook;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionInitHook;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import de.hybris.bootstrap.config.BootstrapConfigException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import de.hybris.platform.util.Config;
import groovy.json.JsonSlurper;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.lang3.StringUtils;
import org.apache.groovy.json.internal.LazyMap;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.core.convert.ConversionService;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import javax.validation.constraints.NotBlank;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_BEANS_GROOVY;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_IMPEX_FILENAME;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_JSON_FILENAME;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.OBJECTS;
import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

/**
 * The default implementation of{@link EasyExtensionService}
 */
public class DefaultEasyExtensionService implements EasyExtensionService {
    private static final String LOAD_BEANS_FOR_EASY_EXTENSION = "Load beans for Easy Extension %s";

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);


    private EasyGitService easyGitService;
    private EasyImportService easyImportService;
    private ConfigurationService configurationService;
    private ScriptingLanguagesService scriptingLanguagesService;
    private DefaultGenericDao<RepositoryModel> repositoryGenericDao;
    private ConversionService conversionService;
    private ModelService modelService;

    private List<EasyExtRedeploymentHook> redeploymentHooks = new ArrayList<>();

    private List<EasyExtensionInitHook> initHooks = new ArrayList<>();

    private KeyGenerator easyExtensionDeploymentIdGenerator;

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
        this.reloadEasyExtensions(EasyExtensionReloadParameters.instance().withPullRepository(pullRepo).withInitProperties(true)
                .withLoadBeans(true).withInitScript(true).withInitImpex(true), repoCode, globalDeploymentId);
    }

    @Override
    public synchronized void reloadEasyExtensions(final EasyExtensionReloadParameters reloadParameters, final String repoCode,
                                                  final String globalDeploymentId) throws EasyCoreException {
        if (easyEnabled()) {
            var deploymentId = easyExtensionDeploymentIdGenerator.generate().toString();

            LOG.info("Reloading Easy Extensions...");
            final RepositoryModel repo = getRepositoryByCode(repoCode);
            Objects.requireNonNull(repo, String.format("repository with code %s is not found", repoCode));
            if (reloadParameters.shouldPullRepository()) {
                LOG.info("Pulling Easy repository...");
                final GIT_STATUS gitResult = easyGitService.pullRepo(repo);
                if (!GIT_STATUS.DONE.equals(gitResult)) {
                    throw new EasyCoreException(gitResult.name());
                }
            }
            if (existsRepoLocation(repo)) {
                redeploymentHooks.forEach(hook -> hook.beforeDeploy(repo, deploymentId, globalDeploymentId));
                executeReload(reloadParameters, repo, deploymentId);
                LOG.info("Easy Extensions reloaded");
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

        return EasyExtension.builder().withId((String) easyJsonMap.get("id"))
                .withVersion((String) easyJsonMap.get("version")).withName((String) easyJsonMap.get("name"))
                .withIcon((String) easyJsonMap.get("icon"))
                .withDescription((String) easyJsonMap.get("description")).withPath(easyExtensionDir.getAbsolutePath())
                .withInit((String) easyJsonMap.get("init")).withGroovyMainPath((String) easyJsonMap.get("groovy_main_path"))
                .withGroovyTestPath((String) easyJsonMap.get("groovy_test_path")).build();

    }

    private void loadEasyExtension(final Tenant tenant, final EasyExtension easyExtension,
                                   final EasyExtensionReloadParameters reloadParameters, String deploymentId) {
        //As the method runs on its own thread, we need to activate the tenant first
        Registry.setCurrentTenant(tenant);
        JaloSession.getCurrentSession().activate();
        loadEasyExtension(easyExtension, reloadParameters, deploymentId);
        JaloSession.deactivate();
        JaloSession.getCurrentSession().close();
        Registry.unsetCurrentTenant();

    }

    private boolean existsRepoLocation(final RepositoryModel repo) {
        boolean existed = true;
        final String location = repo.getLocation();
        if (StringUtils.isBlank(location) || !Files.exists(Paths.get(location))) {
            existed = false;
            // given location doesn't exist, needs to create new one.
            final File repoDir = Paths.get(easyGitService.getEasyExtensionsRootDir(), sanitizeName(repo.getCode())).toFile();

            if (repoDir.mkdirs()) {
                LOG.debug("Created directories: {}", repoDir.getAbsolutePath());
            }
            final String absLocation = repoDir.getAbsolutePath();
            repo.setLocation(absLocation);
            modelService.save(repo);
        }
        return existed;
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

    private void loadEasyExtension(final EasyExtension easyExtension,
                                   final EasyExtensionReloadParameters reloadParameters, final String deploymentId) {
        LOG.debug("Loading Easy Extension {}", easyExtension.getName());
        final var start = Instant.now();
        try {
            redeploymentHooks.forEach(hook -> hook.beforeExtensionDeploy(deploymentId, easyExtension));
            initExtension(easyExtension, reloadParameters);
            redeploymentHooks.forEach(hook -> hook.afterExtensionDeployed(deploymentId, easyExtension));
        } catch (final EasyCoreException e) {
            LOG.error("Error initializing Easy Extension {}", easyExtension.getName(), e);
            redeploymentHooks.forEach(hook -> hook.afterException(deploymentId, easyExtension, e));
        }

        final Instant end = Instant.now();
        final Duration timeElapsed = Duration.between(start, end);
        LOG.debug("Easy Extension {} loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
    }

    protected void initExtension(final EasyExtension easyExtension, final EasyExtensionReloadParameters reloadParameters) throws EasyCoreException {
        beforeInitExtension(easyExtension);
        initProperties(easyExtension, reloadParameters.shouldInitProperties());
        loadBeans(easyExtension, reloadParameters.shouldLoadBeans());
        initImpEx(easyExtension, reloadParameters.shouldInitImpex());
        initScript(easyExtension, reloadParameters.shouldInitScript());
        afterInitExtension(easyExtension);
    }

    private void beforeInitExtension(EasyExtension easyExtension) {
        initHooks.forEach(hook -> hook.beforeInit(easyExtension));
    }

    private void afterInitExtension(EasyExtension easyExtension) {
        initHooks.forEach(hook -> hook.afterInit(easyExtension));
    }

    private void initProperties(final EasyExtension easyExtension, final boolean initProperties) {
        if (!initProperties) {
            return;
        }

        final var propertiesFile = Paths.get(easyExtension.getPath(), EASY_PROPERTIES_FILENAME);

        if (!Files.exists(propertiesFile)) {
            return;
        }

        final var envProps = loadProperties(propertiesFile.toFile());

        for (final Entry<Object, Object> envProp : envProps.entrySet()) {
            Config.setParameter((String) envProp.getKey(), (String) envProp.getValue());
        }

    }

    private Properties loadProperties(final File resource) {
        try (var reader = new FileInputStream(resource)) {
            final var props = new Properties();
            props.load(reader);
            return props;
        } catch (final IOException e) {
            throw new BootstrapConfigException("Can not load properties from " + resource.getAbsolutePath(), e);
        }
    }

    private void loadBeans(final EasyExtension easyExtension, final boolean loadBeans) throws EasyCoreException {
        if (!loadBeans) {
            return;
        }
        try {
            var contexts = getContexts();
            for (final Entry<ClassLoader, WebApplicationContext> context : contexts.entrySet()) {
                final ApplicationContext applicationContext = context.getValue();

                final String applicationName = applicationContext.getApplicationName();
                if (isApplicationIncluded(applicationName)) {
                    loadBeans(easyExtension, applicationContext);
                }
            }
        } catch (MultipleCompilationErrorsException exception) {
            throw new EasyCoreException(exception.getMessage(), exception);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<ClassLoader, WebApplicationContext> getContexts() throws EasyCoreException {
        try {
            final var field = findField(ContextLoader.class, "currentContextPerThread");
            if (null != field) {
                makeAccessible(field);

                return (Map<ClassLoader, WebApplicationContext>) field.get(HybrisContextLoaderListener.class);
            }
        } catch (IllegalAccessException exception) {
            throw new EasyCoreException(exception.getMessage(), exception);
        }
        return Collections.emptyMap();
    }

    private boolean isApplicationIncluded(String applicationName) {

        final var easyApplicationContextIncludeEnabled = configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED);

        //if include is not enabled, include all applications
        if (!easyApplicationContextIncludeEnabled) {
            return true;
        }

        //if application in included list, include
        final var easyApplicationContextIncludeList = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST);

        //if no application name, replace by "default"
        if (StringUtils.isEmpty(applicationName)) {
            applicationName = "default";
        }

        final Stream<String> streamEasyApplicationContextIncludeList = Arrays.stream(easyApplicationContextIncludeList.split(","));
        final String myApplicationName = applicationName;

        return streamEasyApplicationContextIncludeList.anyMatch(name -> name.equals(myApplicationName));
    }

    private void loadBeans(final EasyExtension easyExtension, final ApplicationContext applicationContext) {
        if (!Files.exists(Paths.get(easyExtension.getGroovySrcExtensionPath(), EASY_BEANS_GROOVY))) {
            LOG.warn("Loading beans for Easy Extension '{}' failed. File '{}' is missing in directory: {}", easyExtension.getName(), EASY_BEANS_GROOVY, easyExtension.getGroovySrcExtensionPath());
            return;
        }

        LOG.debug("Loading beans for web application {} and Easy Extension {}...", applicationContext.getApplicationName(), easyExtension.getName());

        loadBeansWithGroovyEngine(easyExtension, applicationContext);
    }

    private void loadBeansWithGroovyEngine(final EasyExtension easyExtension, final ApplicationContext applicationContext) {
        final var start = Instant.now();
        final GroovyScriptEngine engine;

        try {

            final var binding = new Binding();
            binding.setVariable("spring", applicationContext);

            engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());
            engine.loadScriptByName(EASY_BEANS_GROOVY);
            engine.run(EASY_BEANS_GROOVY, binding);

            final var end = Instant.now();
            final var timeElapsed = Duration.between(start, end);
            LOG.debug("Easy Extension {} beans loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
        } catch (final Exception e) {
            LOG.error(String.format(LOAD_BEANS_FOR_EASY_EXTENSION, easyExtension.getName()) + " failed.", e);
        }
    }

    private void initImpEx(final EasyExtension easyExtension, final boolean initImpex) {
        if (!initImpex) {
            return;
        }

        final String file = easyExtension.getPath() + File.separator + EASY_IMPEX_FILENAME;
        final var impexFile = new File(file);

        if (!impexFile.exists()) {
            return;
        }

        easyImportService.importImpexFile(impexFile, false);
    }

    private void initScript(final EasyExtension easyExtension, final boolean initScript) {
        if (!initScript) {
            return;
        }

        final String initRelativeFilePath = easyExtension.getInit();
        if (StringUtils.isEmpty(initRelativeFilePath)) {
            return;
        }

        final var initFile = new File(easyExtension.getGroovySrcExtensionPath() + File.separator + initRelativeFilePath);
        if (!initFile.exists()) {
            LOG.error("Init Easy Extension {} failed. File '{}' is missing.", easyExtension.getName(), initRelativeFilePath);
            return;
        }


        LOG.info("Initializing Easy Extension {} ...", easyExtension.getName());
        final var start = Instant.now();

        GroovyScriptEngine engine;
        try {
            engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());

            final var binding = new Binding();
            binding.setVariable("spring", Registry.getApplicationContext());

            engine.run(initRelativeFilePath, binding);

            final var end = Instant.now();
            final var timeElapsed = Duration.between(start, end);
            LOG.info("Easy Extension {} initialized in {} ms", easyExtension.getName(), timeElapsed.toMillis());
        } catch (final Exception e) {
            LOG.error("Init Easy Extension {}", easyExtension.getName(), e);
        }
    }

    /**
     * @return the easyGitService
     */
    public EasyGitService getEasyGitService() {
        return easyGitService;
    }

    /**
     * @param easyGitService the easyGitService to set
     */
    public void setEasyGitService(final EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }

    /**
     * @return the easyImportService
     */
    public EasyImportService getEasyImportService() {
        return easyImportService;
    }

    /**
     * @param easyImportService the easyImportService to set
     */
    public void setEasyImportService(final EasyImportService easyImportService) {
        this.easyImportService = easyImportService;
    }

    /**
     * @return the scriptingLanguagesService
     */
    public ScriptingLanguagesService getScriptingLanguagesService() {
        return scriptingLanguagesService;
    }

    /**
     * @param scriptingLanguagesService the scriptingLanguagesService to set
     */
    public void setScriptingLanguagesService(final ScriptingLanguagesService scriptingLanguagesService) {
        this.scriptingLanguagesService = scriptingLanguagesService;
    }

    /**
     * @return the configurationService
     */
    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

    /**
     * @param configurationService the configurationService to set
     */
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    @Override
    public List<Repository> getRepositories() {
        final List<RepositoryModel> repositories = this.repositoryGenericDao.find();
        return repositories.stream().map(model -> conversionService.convert(model, Repository.class)).filter(Objects::nonNull)
                .sorted(Comparator.comparing(Repository::getCode)).collect(Collectors.toList());
    }

    protected String sanitizeName(@NotBlank final String input) {
        return StringUtils.substring(
                Optional.ofNullable(input).map(i -> i.replaceAll("[^A-Za-z0-9]", "")).orElse(UUID.randomUUID().toString()), 0, 10);
    }

    public void setRedeploymentHooks(List<EasyExtRedeploymentHook> redeploymentHooks) {
        this.redeploymentHooks = Collections.unmodifiableList(redeploymentHooks);
    }

    private EasyForkJoinWorkerThread getWorkerThread(ForkJoinPool pool) {
        var workerThread = new EasyForkJoinWorkerThread(pool);
        workerThread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
        return workerThread;
    }

    public void setEasyExtensionDeploymentIdGenerator(KeyGenerator easyExtensionDeploymentIdGenerator) {
        this.easyExtensionDeploymentIdGenerator = easyExtensionDeploymentIdGenerator;
    }

    public void setRepositoryGenericDao(DefaultGenericDao<RepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setConversionService(ConversionService conversionService) {
        this.conversionService = conversionService;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    private static class EasyForkJoinWorkerThread extends ForkJoinWorkerThread {
        EasyForkJoinWorkerThread(final ForkJoinPool pool) {
            super(pool);
        }
    }

    protected boolean easyEnabled() {
        return configurationService.getConfiguration().getBoolean("easy.enabled", true);
    }

    @Override
    public void updateRepository(final String code) throws EasyCoreException {
        final RepositoryModel repository = getRepositoryByCode(code);
        // validate location
        existsRepoLocation(repository);
        // then pull repository anyway as it is update action on repository
        GIT_STATUS result = easyGitService.pullRepo(repository);
        if (GIT_STATUS.DONE.equals(result)) {
            List<EasyExtension> easyExtensions = this.parseEasyExtensions(repository);
            this.updateRepository(repository, easyExtensions);
        }
    }

    /**
     * wrapping boilerplate check for repo code in method.
     */
    protected RepositoryModel getRepositoryByCode(final String code) {
        final List<RepositoryModel> repoList = repositoryGenericDao.find(Map.of(RepositoryModel.CODE, code));
        final Optional<RepositoryModel> r = repoList.stream().findFirst();
        if (r.isEmpty()) {
            throw new NoSuchElementException(String.format("repository with code: %s does not exist", code));
        }
        return r.get();
    }

    public void setInitHooks(List<EasyExtensionInitHook> initHooks) {
        this.initHooks = initHooks;
    }

}

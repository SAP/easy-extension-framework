/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.EasyImportService;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtRedeploymentHook;
import com.sap.cx.boosters.easy.core.service.hook.EasyExtensionInitHook;
import de.hybris.bootstrap.config.BootstrapConfigException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import de.hybris.platform.util.Config;
import groovy.json.JsonSlurper;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.groovy.json.internal.LazyMap;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.stream.Stream;

import static org.springframework.util.ReflectionUtils.findField;
import static org.springframework.util.ReflectionUtils.makeAccessible;

/**
 * The default implementation of{@link EasyExtensionService}
 */
public class DefaultEasyExtensionService implements EasyExtensionService {
    private static final String LOAD_BEANS_FOR_EASY_EXTENSION = "Load beans for Easy Extension %s";

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);

    private static final String EASY_BEANS_GROOVY = "EasyBeans.groovy";
    private static final String EASY_JSON_FILENAME = "easy.json";
    private static final String EASY_PROPERTIES_FILENAME = "easy.properties";
    private static final String EASY_IMPEX_FILENAME = "easy.impex";

    public static final boolean PULL_REPO_ENABLED = true;
    public static final boolean INIT_PROPERTIES_ENABLED = true;
    public static final boolean LOAD_BEANS_ENABLED = true;
    public static final boolean INIT_SCRIPTS_ENABLED = true;
    public static final boolean INIT_IMPEX_ENABLED = true;

    private EasyGitService easyGitService;
    private EasyImportService easyImportService;
    private ConfigurationService configurationService;
    private ScriptingLanguagesService scriptingLanguagesService;

    private List<EasyExtRedeploymentHook> redeploymentHooks = new ArrayList<>();

    private List<EasyExtensionInitHook> initHooks = new ArrayList<>();

    private List<EasyExtension> easyExtensions = new ArrayList<>();

    private KeyGenerator easyExtensionDeploymentIdGenerator;

    @Override
    public boolean loadEasyExtensionsAtStartup() {
        return configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED, true);
    }

    @Override
    public void reloadEasyExtensions(final String secret, final String globalDeploymentId) throws EasyCoreException {
        reloadEasyExtensions(PULL_REPO_ENABLED, INIT_PROPERTIES_ENABLED, LOAD_BEANS_ENABLED, INIT_SCRIPTS_ENABLED, INIT_IMPEX_ENABLED, secret, globalDeploymentId);
    }

    @Override
    public synchronized void reloadEasyExtensions(final boolean pullRepo, final boolean initProperties, final boolean loadBeans, final boolean initScript, final boolean initImpex, final String secret, final String globalDeploymentId) throws EasyCoreException {
        if (easyEnabled()) {
            var deploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            try {
                LOG.info("Reloading Easy Extensions...");
                if (pullRepo) {
                    LOG.info("Pulling Easy repository...");
                    easyGitService.pullRepo(easyGitService.getEasyExtensionsDir(), secret);
                }
                redeploymentHooks.forEach(hook -> hook.beforeDeploy(deploymentId, globalDeploymentId));
                final var easyExtensionsDir = new File(easyGitService.getEasyExtensionsDir());
                easyExtensions = Collections.synchronizedList(new ArrayList<>());

                executeReload(initProperties, loadBeans, initScript, initImpex, easyExtensionsDir, deploymentId);
                LOG.info("Easy Extensions reloaded");
            } catch (EasyCoreException exception) {
                redeploymentHooks.forEach(hook -> hook.afterException(deploymentId, null, exception));
                throw exception;
            }
        } else {
            throw new EasyCoreException("Easy extensions redeployment is not enabled in the current setup!");
        }
    }

    private void executeReload(boolean initProperties, boolean loadBeans, boolean initScript, boolean initImpex, File easyExtensionsDir, String deploymentId) {
        int parallelism = ForkJoinPool.getCommonPoolParallelism();
        final var sParallelism = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM);
        if (StringUtils.isNotEmpty(sParallelism)) {
            parallelism = Integer.parseInt(sParallelism);
        }
        final var reloadEasyExtensionsThreadPool = new ForkJoinPool(parallelism, this::getWorkerThread, null, false);

        try {
            final var currentTenant = Registry.getCurrentTenant();

            reloadEasyExtensionsThreadPool.submit(() -> Arrays.stream(Objects.requireNonNull(easyExtensionsDir.listFiles())).filter(fold -> Files.isDirectory(fold.toPath())).filter(fold -> {
                try {
                    return !Files.isHidden(fold.toPath());
                } catch (final IOException e) {
                    LOG.warn("skipping file: {}. Could not read", fold);
                    return false;
                }
            }).parallel().forEach(easyExtension -> loadEasyExtension(currentTenant, easyExtension, initProperties, loadBeans, initImpex, initScript, deploymentId)));

        } finally {
            reloadEasyExtensionsThreadPool.shutdown();
        }
    }

    private void loadEasyExtension(final Tenant tenant, final File easyExtensionDir, final boolean initProperties, final boolean loadBeans, final boolean initImpex, final boolean initScript, final String deploymentId) {
        //As the method runs on its own thread, we need to activate the tenant first
        try {
            Registry.setCurrentTenant(tenant);
            JaloSession.getCurrentSession().activate();
            if (ArrayUtils.isNotEmpty(easyExtensionDir.listFiles())) {
                loadEasyExtension(easyExtensionDir, initProperties, loadBeans, initImpex, initScript, deploymentId);
            } else {
                LOG.debug("Directory '{}' is empty, ignoring it.", easyExtensionDir);
            }
        } catch (final EasyCoreException e) {
            LOG.warn("Could not reload extensions from directory {}. Reason: {}", easyExtensionDir, e.getMessage());
            LOG.debug("Could not reload extensions from directory {}.", easyExtensionDir, e);
        } finally {
            JaloSession.deactivate();
            JaloSession.getCurrentSession().close();
            Registry.unsetCurrentTenant();
        }

    }

    private void loadEasyExtension(final File easyExtensionDir, final boolean initProperties, final boolean loadBeans, final boolean initImpex, final boolean initScript, final String deploymentId) throws EasyCoreException {

        if (!easyExtensionDir.exists()) {
            try {
                Files.createDirectories(easyExtensionDir.toPath());
            } catch (IOException exception) {
                throw new EasyCoreException(exception.getMessage(), exception);
            }
        }

        final var easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
        if (!easyExtensionJsonFile.exists() || !easyExtensionJsonFile.isFile()) {
            final var message = String.format("Loading Easy Extension %s failed. File 'easy.json' is missing.", easyExtensionDir.getAbsolutePath());
            if (LOG.isInfoEnabled()) {
                LOG.info(message);
            }
            throw new EasyCoreException(message);
        }
        if (LOG.isDebugEnabled()) {
            LOG.debug(String.format("Loading Easy Extension %s", easyExtensionDir.getName()));
        }
        final var start = Instant.now();
        final var jsonSlurp = new JsonSlurper();
        final LazyMap easyJsonMap = (LazyMap) jsonSlurp.parse(easyExtensionJsonFile);

        final var easyExtension = EasyExtension.builder().withId((String) easyJsonMap.get("id")).withVersion((String) easyJsonMap.get("version")).withName((String) easyJsonMap.get("name")).withIcon((String) easyJsonMap.get("icon")).withDescription((String) easyJsonMap.get("description")).withPath(easyExtensionDir.getAbsolutePath()).withInit((String) easyJsonMap.get("init")).withGroovyMainPath((String) easyJsonMap.get("groovy_main_path")).withGroovyTestPath((String) easyJsonMap.get("groovy_test_path")).build();

        easyExtensions.add(easyExtension);

        try {
            redeploymentHooks.forEach(hook -> hook.beforeExtensionDeploy(deploymentId, easyExtension));
            initExtension(easyExtension, initProperties, loadBeans, initImpex, initScript);
            redeploymentHooks.forEach(hook -> hook.afterExtensionDeployed(deploymentId, easyExtension));
        } catch (final EasyCoreException e) {
            LOG.error("Error initializing Easy Extension {}", easyExtensionDir.getName(), e);
            redeploymentHooks.forEach(hook -> hook.afterException(deploymentId, easyExtension, e));
        }

        final var end = Instant.now();
        final var timeElapsed = Duration.between(start, end);
        LOG.debug("Easy Extension {} loaded in {} ms", easyExtensionDir.getName(), timeElapsed.toMillis());
    }

    protected void initExtension(final EasyExtension easyExtension, final boolean initProperties, final boolean loadBeans, final boolean initImpex, final boolean initScript) throws EasyCoreException {
        beforeInitExtension(easyExtension);
        initProperties(easyExtension, initProperties);
        loadBeans(easyExtension, loadBeans);
        initImpEx(easyExtension, initImpex);
        initScript(easyExtension, initScript);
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
        if (!resource.exists()) {
            throw new BootstrapConfigException("Can not load properties from " + resource.getAbsolutePath());
        }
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
     * @return the easyExtensions
     */
    public List<EasyExtension> getEasyExtensions() {
        return Collections.unmodifiableList(this.easyExtensions);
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

    private static class EasyForkJoinWorkerThread extends ForkJoinWorkerThread {
        EasyForkJoinWorkerThread(final ForkJoinPool pool) {
            super(pool);
        }
    }

    protected boolean easyEnabled() {
        return configurationService.getConfiguration().getBoolean("easy.enabled", true);
    }

    public void setInitHooks(List<EasyExtensionInitHook> initHooks) {
        this.initHooks = initHooks;
    }

}

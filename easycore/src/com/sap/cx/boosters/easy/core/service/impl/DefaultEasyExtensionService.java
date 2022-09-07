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
import de.hybris.bootstrap.config.BootstrapConfigException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import de.hybris.platform.util.Config;
import groovy.json.JsonSlurper;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import groovy.util.ResourceException;
import groovy.util.ScriptException;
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
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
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

    private List<EasyExtRedeploymentHook> redeploymentHooks= new ArrayList<>();

    private List<EasyExtension> easyExtensions = new ArrayList<>();

    @Override
    public boolean loadEasyExtensionsAtStartup() {
        return configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED,
                true);
    }

    @Override
    public void reloadEasyExtensions(final String secret) throws EasyCoreException {
        reloadEasyExtensions(PULL_REPO_ENABLED, INIT_PROPERTIES_ENABLED, LOAD_BEANS_ENABLED, INIT_SCRIPTS_ENABLED,
                INIT_IMPEX_ENABLED, secret);
    }

    @Override
    public synchronized void reloadEasyExtensions(final boolean pullRepo, final boolean initProperties, final boolean loadBeans,
                                                  final boolean initScript, final boolean initImpex, final String secret) throws EasyCoreException {
        if (easyEnabled()) {
            try {
                redeploymentHooks.forEach(EasyExtRedeploymentHook::beforeDeploy);
                LOG.info("Reloading Easy Extensions...");
                if (pullRepo) {
                    LOG.info("Pulling Easy repository...");
                    easyGitService.pullRepo(easyGitService.getEasyExtensionsDir(), secret);
                }

                final File easyExtensionsDir = new File(easyGitService.getEasyExtensionsDir());
                easyExtensions = Collections.synchronizedList(new ArrayList<>());

                executeReload(initProperties, loadBeans, initScript, initImpex, easyExtensionsDir);
                LOG.info("Easy Extensions reloaded");
                redeploymentHooks.forEach(EasyExtRedeploymentHook::afterDeploy);
            } catch (EasyCoreException exception) {
                redeploymentHooks.forEach(hook -> hook.afterException(exception));
                throw exception;
            }
        } else {
            throw new EasyCoreException("Easy extensions redeployment is not enabled in the current setup!");
        }
    }

    private void executeReload(boolean initProperties, boolean loadBeans, boolean initScript, boolean initImpex, File easyExtensionsDir) {
        int parallelism = ForkJoinPool.getCommonPoolParallelism();
        final String sParallelism = configurationService.getConfiguration()
                .getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM);
        if (StringUtils.isNotEmpty(sParallelism)) {
            parallelism = Integer.parseInt(sParallelism);
        }
        final ForkJoinPool reloadEasyExtensionsThreadPool = new ForkJoinPool(parallelism, EasyForkJoinWorkerThread::new, null,
                false);

        try {
            final Tenant currentTenant = Registry.getCurrentTenant();

            reloadEasyExtensionsThreadPool
                    .submit(
                            () -> Arrays.stream(Objects.requireNonNull(easyExtensionsDir.listFiles())).filter(fold -> Files.isDirectory(fold.toPath()))
                                    .filter(fold -> {
                                        try {
                                            return !Files.isHidden(fold.toPath());
                                        } catch (final IOException e) {
                                            LOG.warn("skipping file: {}. Could not read", fold);
                                            return false;
                                        }
                                    }).parallel().forEach(easyExtension -> loadEasyExtension(currentTenant, easyExtension, initProperties, loadBeans, initImpex, initScript)));
        } finally {
            reloadEasyExtensionsThreadPool.shutdown();
            reloadEasyExtensionsThreadPool.isShutdown();
        }
    }

    private void loadEasyExtension(final Tenant tenant, final File easyExtensionDir, final boolean initProperties,
                                   final boolean loadBeans, final boolean initImpex, final boolean initScript) {
        //As the method runs on its own thread, we need to activate the tenant first
        try {
            Registry.setCurrentTenant(tenant);
            JaloSession.getCurrentSession().activate();
            if (ArrayUtils.isNotEmpty(easyExtensionDir.listFiles())) {
                loadEasyExtension(easyExtensionDir, initProperties, loadBeans, initImpex, initScript);
            } else {
                LOG.debug("Directory '{}' is empty, ignoring it.", easyExtensionDir);
            }
        } catch (final EasyCoreException e) {
            LOG.warn("Could not read extensions from directory {}", easyExtensionDir, e);
        } finally {
            JaloSession.deactivate();
            JaloSession.getCurrentSession().close();
            Registry.unsetCurrentTenant();
        }

    }

    private void loadEasyExtension(final File easyExtensionDir, final boolean initProperties, final boolean loadBeans,
                                   final boolean initImpex, final boolean initScript) throws EasyCoreException {
        if (!easyExtensionDir.exists()) {
            try {
                Files.createDirectories(easyExtensionDir.toPath());
            } catch (IOException exception) {
                throw new EasyCoreException(exception.getMessage(), exception);
            }
        }

        final File easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
        if (!easyExtensionJsonFile.exists() || !easyExtensionJsonFile.isFile()) {
            final String message = String.format("Loading Easy Extension %s failed. File 'easy.json' is missing.",
                    easyExtensionDir.getAbsolutePath());
            if (LOG.isInfoEnabled()) {
                LOG.info(message);
            }
            throw new EasyCoreException(message);
        }
        if (LOG.isDebugEnabled()) {
            LOG.debug(String.format("Loading Easy Extension %s", easyExtensionDir.getName()));
        }
        final Instant start = Instant.now();
        final JsonSlurper jsonSlurper = new JsonSlurper();
        final LazyMap easyJsonMap = (LazyMap) jsonSlurper.parse(easyExtensionJsonFile);

        final EasyExtension easyExtension = EasyExtension.builder().withId((String) easyJsonMap.get("id"))
                .withVersion((String) easyJsonMap.get("version")).withName((String) easyJsonMap.get("name"))
                .withIcon((String) easyJsonMap.get("icon"))
                .withDescription((String) easyJsonMap.get("description")).withPath(easyExtensionDir.getAbsolutePath())
                .withInit((String) easyJsonMap.get("init")).withGroovyMainPath((String) easyJsonMap.get("groovy_main_path"))
                .withGroovyTestPath((String) easyJsonMap.get("groovy_test_path")).build();

        easyExtensions.add(easyExtension);

        try {
            initExtension(easyExtension, initProperties, loadBeans, initImpex, initScript);
        } catch (final EasyCoreException e) {
            LOG.error("Error initializing Easy Extension {}", easyExtensionDir.getName(), e);
        }

        final Instant end = Instant.now();
        final Duration timeElapsed = Duration.between(start, end);
        LOG.debug("Easy Extension {} loaded in {} ms", easyExtensionDir.getName(), timeElapsed.toMillis());
    }

    protected void initExtension(final EasyExtension easyExtension, final boolean initProperties, final boolean loadBeans,
                               final boolean initImpex, final boolean initScript) throws EasyCoreException {
        initProperties(easyExtension, initProperties);
        loadBeans(easyExtension, loadBeans);
        initImpEx(easyExtension, initImpex);
        initScript(easyExtension, initScript);
    }

    private void initProperties(final EasyExtension easyExtension, final boolean initProperties) {
        if (!initProperties) {
            return;
        }

        final Path propertiesFile = Paths.get(easyExtension.getPath(), EASY_PROPERTIES_FILENAME);

        if (!Files.exists(propertiesFile)) {
            return;
        }

        final Properties envProps = loadProperties(propertiesFile.toFile());

        for (final Entry<Object, Object> envProp : envProps.entrySet()) {
            Config.setParameter((String) envProp.getKey(), (String) envProp.getValue());
        }

    }

    private Properties loadProperties(final File resource) {
        if (!resource.exists()) {
            throw new BootstrapConfigException("Can not load properties from " + resource.getAbsolutePath());
        }
        try (FileInputStream reader = new FileInputStream(resource)) {
            final Properties props = new Properties();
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
            final Field f = ContextLoader.class.getDeclaredField("currentContextPerThread");
            f.setAccessible(true); //NOSONAR - There is no other ways around

            final Map<ClassLoader, WebApplicationContext> contexts = (Map<ClassLoader, WebApplicationContext>) f.get(HybrisContextLoaderListener.class); //NOSONAR

            for (final Entry<ClassLoader, WebApplicationContext> context : contexts.entrySet()) {
                final ApplicationContext applicationContext = context.getValue();

                final String applicationName = applicationContext.getApplicationName();
                if (isApplicationIncluded(applicationName)) {
                    loadBeans(easyExtension, applicationContext);
                }
            }
        } catch (NoSuchFieldException | IllegalAccessException | MultipleCompilationErrorsException exception) {
            throw new EasyCoreException(exception.getMessage(), exception);
        }
    }

    private boolean isApplicationIncluded(String applicationName) {

        final boolean easyApplicationContextIncludeEnabled = configurationService.getConfiguration()
                .getBoolean(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED);

        //if include is not enabled, include all applications
        if (!easyApplicationContextIncludeEnabled) {
            return true;
        }

        //if application in included list, include
        final String easyApplicationContextIncludeList = configurationService.getConfiguration()
                .getString(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST);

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
            LOG.warn("Loading beans for Easy Extension '{}' failed. File '{}' is missing in directory: {}",
                    easyExtension.getName(), EASY_BEANS_GROOVY, easyExtension.getGroovySrcExtensionPath());
            return;
        }

        LOG.debug("Loading beans for web application {} and Easy Extension {}...",
                applicationContext.getApplicationName(), easyExtension.getName());

        loadBeansWithGroovyEngine(easyExtension, applicationContext);
    }

    private void loadBeansWithGroovyEngine(final EasyExtension easyExtension, final ApplicationContext applicationContext) {
        final Instant start = Instant.now();
        final GroovyScriptEngine engine;

        try {

            final Binding binding = new Binding();
            binding.setVariable("spring", applicationContext);

            engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());
            engine.loadScriptByName(EASY_BEANS_GROOVY);
            engine.run(EASY_BEANS_GROOVY, binding);

            final Instant end = Instant.now();
            final Duration timeElapsed = Duration.between(start, end);
            LOG.debug("Easy Extension {} beans loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
        } catch (final IOException | ResourceException | ScriptException e) {
            LOG.error(String.format(LOAD_BEANS_FOR_EASY_EXTENSION, easyExtension.getName()) + " failed.", e);
        }
    }

    private void initImpEx(final EasyExtension easyExtension, final boolean initImpex) {
        if (!initImpex) {
            return;
        }

        final String file = easyExtension.getPath() + File.separator + EASY_IMPEX_FILENAME;
        final File impexFile = new File(file);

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

        final File initFile = new File(easyExtension.getGroovySrcExtensionPath() + File.separator + initRelativeFilePath);
        if (!initFile.exists()) {
            LOG.error("Init Easy Extension {} failed. File '{}' is missing.", easyExtension.getName(), initRelativeFilePath);
            return;
        }


        LOG.info("Initializing Easy Extension {} ...", easyExtension.getName());
        final Instant start = Instant.now();

        GroovyScriptEngine engine;
        try {
            engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());

            final Binding binding = new Binding();
            binding.setVariable("spring", Registry.getApplicationContext());
            binding.setVariable("out", System.out); //NOSONAR - Passed to groovy context
            binding.setVariable("err", System.err); //NOSONAR - Passed to groovy context

            engine.run(initRelativeFilePath, binding);

            final Instant end = Instant.now();
            final Duration timeElapsed = Duration.between(start, end);
            LOG.debug("Easy Extension {} initialized in {} ms", easyExtension.getName(), timeElapsed.toMillis());
        } catch (final IOException | ResourceException | ScriptException e) {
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
        this.redeploymentHooks = redeploymentHooks;
    }

    private static class EasyForkJoinWorkerThread extends ForkJoinWorkerThread {
        EasyForkJoinWorkerThread(final ForkJoinPool pool) {
            super(pool);
            setContextClassLoader(Thread.currentThread().getContextClassLoader()); //NOSONAR To prevent classloader issue with JAXB
        }
    }

    private boolean easyEnabled() {
        return configurationService.getConfiguration().getBoolean("easy.enabled", true);
    }

}

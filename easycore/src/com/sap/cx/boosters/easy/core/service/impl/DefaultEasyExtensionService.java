/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import de.hybris.bootstrap.config.BootstrapConfigException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.scripting.engine.ScriptExecutable;
import de.hybris.platform.scripting.engine.ScriptExecutionResult;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.scripting.engine.content.ScriptContent;
import de.hybris.platform.scripting.engine.content.impl.SimpleScriptContent;
import de.hybris.platform.scripting.enums.ScriptType;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.spring.HybrisContextLoaderListener;
import de.hybris.platform.util.Config;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Properties;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.stream.Stream;

import org.apache.groovy.json.internal.LazyMap;
import org.codehaus.groovy.control.CompilationFailedException;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.customizers.ImportCustomizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.EasyImportService;

import groovy.json.JsonSlurper;
import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import groovy.util.GroovyScriptEngine;
import groovy.util.ResourceException;
import groovy.util.ScriptException;


public class DefaultEasyExtensionService implements EasyExtensionService
{
	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);

	private static final String EASY_JSON_FILENAME = "easy.json";
	private static final String EASY_PROPERTIES_FILENAME = "easy.properties";
	private static final String EASY_IMPEX_FILENAME = "easy.impex";

	public static final boolean PULL_REPO_ENABLED = true;
	public static final boolean PULL_REPO_DISABLED = false;
	public static final boolean INIT_PROPERTIES_ENABLED = true;
	public static final boolean INIT_PROPERTIES_DISABLED = false;
	public static final boolean LOAD_BEANS_ENABLED = true;
	public static final boolean LOAD_BEANS_DISABLED = false;
	public static final boolean INIT_SCRIPTS_ENABLED = true;
	public static final boolean INIT_SCRIPTS_DISABLED = false;
	public static final boolean INIT_IMPEX_ENABLED = true;
	public static final boolean INIT_IMPEX_DISABLED = false;

	private EasyGitService easyGitService;
	private EasyImportService easyImportService;
	private ConfigurationService configurationService;
	private ScriptingLanguagesService scriptingLanguagesService;

	private List<EasyExtension> easyExtensions = new ArrayList<>();

	@Override
	public boolean loadEasyExtensionsAtStartup()
	{
		return configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED,
				true);
	}

	@Override
	/**
	 * Reload easy extensions: pull the extensions from the repository, initialize the properties, load beans, initialize
	 * easy ImpEx file and execute Init Groovy script
	 */
	public void reloadEasyExtensions(final String secret) throws Exception
	{
		LOG.info("Reloading Easy Extensions...");
		reloadEasyExtensions(PULL_REPO_ENABLED, INIT_PROPERTIES_ENABLED, LOAD_BEANS_ENABLED, INIT_SCRIPTS_ENABLED,
				INIT_IMPEX_ENABLED, secret);
		LOG.info("Easy Extensions reloaded");
	}

	@Override
	/**
	 * Reload beans define in all extensions and for all web application contexts
	 */
	public void reloadEasyBeans(final String secret) throws Exception
	{
		LOG.info("Reloading Easy Beans...");
		reloadEasyExtensions(PULL_REPO_DISABLED, INIT_PROPERTIES_DISABLED, LOAD_BEANS_ENABLED, INIT_SCRIPTS_DISABLED,
				INIT_IMPEX_DISABLED, secret);
		LOG.info("Easy Beans reloaded");
	}

	@Override
	public synchronized void reloadEasyExtensions(final boolean pullRepo, final boolean initProperties, final boolean loadBeans,
			final boolean initScript, final boolean initImpex, final String secret) throws Exception
	{
		if (pullRepo)
		{
			LOG.info("Pulling Easy repository...");

			easyGitService.pullRepo(easyGitService.getEasyExtensionsDir(), secret);
		}

		final File easyExtensionsDir = new File(easyGitService.getEasyExtensionsDir());
		easyExtensions = Collections.synchronizedList(new ArrayList<EasyExtension>());

		int parrallelism = ForkJoinPool.getCommonPoolParallelism();
		final String sParrallelism = configurationService.getConfiguration()
				.getString(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM);
		if (sParrallelism != null && !sParrallelism.equals(""))
		{
			parrallelism = Integer.valueOf(sParrallelism).intValue();
		}

		final ForkJoinPool reloadEasyExtensionsThreadPool = new ForkJoinPool(parrallelism, EasyForkJoinWorkerThread::new, null,
				false);

		try
		{
			final Tenant currentTenant = Registry.getCurrentTenant();
			reloadEasyExtensionsThreadPool
					.submit(
							() -> Arrays.asList(easyExtensionsDir.listFiles()).stream().filter(fold -> Files.isDirectory(fold.toPath()))
									.filter(fold -> {
										try
										{
											return !Files.isHidden(fold.toPath());
										}
										catch (final IOException e)
										{
											LOG.warn(String.format("skipping file: %s. Could not read", fold));
											return false;
										}
									}).parallel().forEach(easyExtension -> {
						loadEasyExtension(currentTenant, easyExtension, initProperties, loadBeans, initImpex, initScript);
					}));
		}
		finally
		{
			reloadEasyExtensionsThreadPool.shutdown();
		}

	}

	private void loadEasyExtension(final Tenant tenant, final File easyExtensionDir, final boolean initProperties,
			final boolean loadBeans, final boolean initImpex, final boolean initScript)
	{
		//As the method runs on its own thread, we need to activate the tenant first
		try
		{
			Registry.setCurrentTenant(tenant);
			JaloSession.getCurrentSession().activate();
			loadEasyExtension(easyExtensionDir, initProperties, loadBeans, initImpex, initScript);
		}
		catch (final IOException e)
		{
			LOG.warn(String.format("could not read extensions from directory %s", easyExtensionDir), e);
		}
		finally
		{
			//@TODO Create NullPointerException with DefaultTenantService.getCurrentTenantId() from the caller
			JaloSession.deactivate();
			JaloSession.getCurrentSession().close();
			Registry.unsetCurrentTenant();
		}

	}

	private void loadEasyExtension(final File easyExtensionDir, final boolean initProperties, final boolean loadBeans,
			final boolean initImpex, final boolean initScript) throws IOException
	{
		if (!easyExtensionDir.exists())
		{
			Files.createDirectories(easyExtensionDir.toPath());
		}

		final File easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
		if (!easyExtensionJsonFile.exists() || !easyExtensionJsonFile.isFile())
		{
			final String message = String.format("Loading Easy Extension %s failed. File 'easy.json' is missing.",
					easyExtensionDir.getAbsolutePath());
			LOG.debug(message);
			throw new IOException(message);
		}

		LOG.info("Loading Easy Extension " + easyExtensionDir.getName());
		final Instant start = Instant.now();
		final JsonSlurper jsonSlurper = new JsonSlurper();
		final LazyMap easyJsonMap = (LazyMap) jsonSlurper.parse(easyExtensionJsonFile);

		final EasyExtension easyExtension = EasyExtension.builder().withName((String) easyJsonMap.get("name"))
				.withVersion((String) easyJsonMap.get("version")).withPath(easyExtensionDir.getAbsolutePath())
				.withInit((String) easyJsonMap.get("init")).withGroovyMainPath((String) easyJsonMap.get("groovy_main_path"))
				.withGroovyTestPath((String) easyJsonMap.get("groovy_test_path")).build();

		easyExtensions.add(easyExtension);

		try
		{
			initExtension(easyExtension, initProperties, loadBeans, initImpex, initScript);
		}
		catch (final Exception e)
		{
			LOG.error("Error initializing Easy Extension " + easyExtensionDir.getName(), e);
		}

		final Instant end = Instant.now();
		final Duration timeElapsed = Duration.between(start, end);
		LOG.debug("Easy Extension " + easyExtensionDir.getName() + " loaded in " + timeElapsed.toMillis() + " ms");
	}

	private void initExtension(final EasyExtension easyExtension, final boolean initProperties, final boolean loadBeans,
			final boolean initImpex, final boolean initScript) throws Exception
	{
		initProperties(easyExtension, initProperties);
		loadBeans(easyExtension, loadBeans);
		initImpEx(easyExtension, initImpex);
		initScript(easyExtension, initScript);
	}

	private void initProperties(final EasyExtension easyExtension, final boolean initProperties)
	{
		if (!initProperties)
		{
			return;
		}

		final Path propertiesFile = Paths.get(easyExtension.getPath(), EASY_PROPERTIES_FILENAME);

		if (!Files.exists(propertiesFile))
		{
			return;
		}

		final Properties envProps = loadProperties(propertiesFile.toFile());

		for (final Entry<Object, Object> envProp : envProps.entrySet())
		{
			Config.setParameter((String) envProp.getKey(), (String) envProp.getValue());
		}

	}

	private Properties loadProperties(final File resource)
	{
		if (!resource.exists())
		{
			throw new BootstrapConfigException("Can not load properties from " + resource.getAbsolutePath());
		}
		try (FileInputStream reader = new FileInputStream(resource))
		{
			final Properties props = new Properties();
			props.load(reader);
			return props;
		}
		catch (final IOException e)
		{
			throw new BootstrapConfigException("Can not load properties from " + resource.getAbsolutePath(), e);
		}
	}

	private void loadBeans(final EasyExtension easyExtension, final boolean loadBeans) throws Exception
	{
		if (!loadBeans)
		{
			return;
		}

		final Field f = ContextLoader.class.getDeclaredField("currentContextPerThread");
		f.setAccessible(true);

		//TODO Should we add Registry.getCoreApplicationContext()?
		//final ApplicationContext coreApplicationContext = Registry.getCoreApplicationContext();
		//loadBeans(easyExtension, coreApplicationContext);

		final Map<ClassLoader, WebApplicationContext> contexts = (Map<ClassLoader, WebApplicationContext>) f
				.get(HybrisContextLoaderListener.class);

		for (final Entry<ClassLoader, WebApplicationContext> context : contexts.entrySet())
		{
			final ApplicationContext applicationContext = context.getValue();

			final String applicationName = applicationContext.getApplicationName();
			if (isApplicationIncluded(applicationName))
			{
				loadBeans(easyExtension, applicationContext);
			}
		}
	}

	private boolean isApplicationIncluded(String applicationName)
	{

		final boolean easyApplicationContextIncludeEnabled = configurationService.getConfiguration()
				.getBoolean(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED);

		//if include is not enabled, include all applications
		if (easyApplicationContextIncludeEnabled == false)
		{
			return true;
		}

		//if application in the include list, include
		final String easyApplicationContextIncludeList = configurationService.getConfiguration()
				.getString(EasyCoreConstants.CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST);

		//if no application name, replace by "default"
		if (applicationName.equals(""))
		{
			applicationName = "default";
		}

		final Stream<String> streamEasyApplicationContextIncludeList = Arrays.stream(easyApplicationContextIncludeList.split(","));
		final String myApplicationName = applicationName;

		if (streamEasyApplicationContextIncludeList.anyMatch(name -> name.toString().equals(myApplicationName)))
		{
			return true;
		}
		else
		{
			return false;
		}
	}

	private void loadBeans(final EasyExtension easyExtension, final ApplicationContext applicationContext)
	{

		final File beansFile = new File(easyExtension.getGroovySrcExtensionPath() + File.separator + "EasyBeans.groovy");
		if (!beansFile.exists())
		{
			LOG.debug("Loading beans for Easy Extension " + easyExtension.getName()
					+ " failed. File 'EasyBeansScript.groovy' is missing.");
			return;
		}

		final String beanRelativeFilePath = beansFile.getAbsolutePath();

		LOG.debug("Loading beans for web application " + applicationContext.getApplicationName() + " and Easy Extension "
				+ easyExtension.getName() + "...");

		loadBeansWithGroovyEngine(easyExtension, applicationContext);

	}

	private void loadBeansWithGroovyShell(final EasyExtension easyExtension, final ApplicationContext applicationContext)
	{
		final Instant start = Instant.now();

		final Binding binding = new Binding();
		binding.setVariable("spring", applicationContext);

		final CompilerConfiguration config = new CompilerConfiguration();
		config.setClasspath(easyExtension.getGroovySrcExtensionPath());

		final ImportCustomizer ic = new ImportCustomizer();
		config.addCompilationCustomizers(ic);

		final ClassLoader classloader = this.getClass().getClassLoader();
		final GroovyShell shell = new GroovyShell(classloader, binding, config);
		final File beansFile = new File(
				easyExtension.getGroovySrcExtensionPath() + File.separator + "RegisterEasyBeansScript.groovy");

		try
		{
			shell.evaluate(beansFile);
		}
		catch (final CompilationFailedException e)
		{
			LOG.error("RegisterEasyBeansScript.groovy compilation failed", e);
		}
		catch (final IOException e)
		{
			LOG.error("Error with RegisterEasyBeansScript.groovy", e);
		}

		final Instant end = Instant.now();
		final Duration timeElapsed = Duration.between(start, end);
		LOG.debug("Easy Extension " + easyExtension.getName() + " beans loaded in " + timeElapsed.toMillis() + " ms");
	}

	private void loadBeansWithGroovyEngine(final EasyExtension easyExtension, final ApplicationContext applicationContext)
	{
		final Instant start = Instant.now();
		final GroovyScriptEngine engine;

		try
		{

			final Binding binding = new Binding();
			binding.setVariable("spring", applicationContext);

			engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());
			engine.loadScriptByName("EasyBeans.groovy");
			engine.run("EasyBeans.groovy", binding);

			final Instant end = Instant.now();
			final Duration timeElapsed = Duration.between(start, end);
			LOG.debug("Easy Extension " + easyExtension.getName() + " beans loaded in " + timeElapsed.toMillis() + " ms");
		}
		catch (final IOException e)
		{
			LOG.error("Load beans for Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final ResourceException e)
		{
			LOG.error("Load beans for Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final ScriptException e)
		{
			LOG.error("Load beans for Easy Extension " + easyExtension.getName() + " failed", e);
		}
	}


	private void loadBeansWithScriptingLanguagesService(final EasyExtension easyExtension,
			final ApplicationContext applicationContext)
	{

		final String beansFilePath = easyExtension.getGroovySrcExtensionPath() + File.separator + "EasyBeans.groovy";
		String script = null;
		try
		{
			script = Files.readString(Paths.get(beansFilePath));
		}
		catch (final IOException e)
		{
			LOG.error("EasyBeans.groovy cannot be read", e);
		}

		final Map<String, Object> ctx = new HashMap<String, Object>();
		ctx.put("spring", applicationContext);

		try
		{
			final ScriptContent scriptContent = new SimpleScriptContent(ScriptType.GROOVY.getCode(), script);

			final ScriptExecutable executable = scriptingLanguagesService.getExecutableByContent(scriptContent);
			final ScriptExecutionResult result = executable.execute(ctx);
		}
		catch (final Exception e)
		{
			LOG.error("Script execution error: " + e.getMessage());
		}

		LOG.debug("Load beans for Easy Extension " + easyExtension.getName() + "...");
		GroovyScriptEngine engine;
		try
		{
			engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());

			final Binding binding = new Binding();
			binding.setVariable("spring", applicationContext);
			engine.run("EasyBeans.groovy", binding);

			LOG.debug("Easy Extension " + easyExtension.getName() + " loaded");
		}

		catch (final IOException e)
		{
			LOG.error("Load beans for Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final ResourceException e)
		{
			LOG.error("Load beans for Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final ScriptException e)
		{
			LOG.error("Load beans for Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final Exception e)
		{
			LOG.error("Load beans for Easy Extension " + easyExtension.getName() + " failed", e);
		}

	}

	private void initImpEx(final EasyExtension easyExtension, final boolean initImpex)
	{
		if (!initImpex)
		{
			return;
		}

		final String file = easyExtension.getPath() + File.separator + EASY_IMPEX_FILENAME;
		final File impexFile = new File(file);

		if (!impexFile.exists())
		{
			return;
		}

		easyImportService.importImpexFile(impexFile, false);
	}

	private void initScript(final EasyExtension easyExtension, final boolean initScript)
	{
		if (!initScript)
		{
			return;
		}

		final String initRelativeFilePath = easyExtension.getInit();
		if (initRelativeFilePath == null || initRelativeFilePath.equals(""))
		{
			return;
		}

		final File initFile = new File(easyExtension.getGroovySrcExtensionPath() + File.separator + initRelativeFilePath);
		if (!initFile.exists())
		{
			LOG.error("Init Easy Extension " + easyExtension.getName() + " failed. File '" + initRelativeFilePath + "' is missing.");
			return;
		}



		LOG.info("Initializing Easy Extension " + easyExtension.getName() + "...");
		final Instant start = Instant.now();

		GroovyScriptEngine engine;
		try
		{
			engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());

			final Binding binding = new Binding();
			binding.setVariable("spring", de.hybris.platform.core.Registry.getApplicationContext());
			binding.setVariable("out", System.out);
			binding.setVariable("err", System.err);

			final Map easyResults = (Map) engine.run(initRelativeFilePath, binding);

			final Instant end = Instant.now();
			final Duration timeElapsed = Duration.between(start, end);
			LOG.debug("Easy Extension " + easyExtension.getName() + " initialized in " + timeElapsed.toMillis() + " ms");
		}

		catch (final IOException e)
		{
			LOG.error("Init Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final ResourceException e)
		{
			LOG.error("Init Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final ScriptException e)
		{
			LOG.error("Init Easy Extension " + easyExtension.getName() + " failed", e);
		}
		catch (final Exception e)
		{
			LOG.error("Init Easy Extension " + easyExtension.getName() + " failed", e);
		}
	}

	/**
	 * @return the easyGitService
	 */
	public EasyGitService getEasyGitService()
	{
		return easyGitService;
	}

	/**
	 * @param easyGitService
	 *           the easyGitService to set
	 */
	public void setEasyGitService(final EasyGitService easyGitService)
	{
		this.easyGitService = easyGitService;
	}

	/**
	 * @return the easyImportService
	 */
	public EasyImportService getEasyImportService()
	{
		return easyImportService;
	}

	/**
	 * @param easyImportService
	 *           the easyImportService to set
	 */
	public void setEasyImportService(final EasyImportService easyImportService)
	{
		this.easyImportService = easyImportService;
	}

	/**
	 * @return the easyExtensions
	 */
	public List<EasyExtension> getEasyExtensions()
	{
		return easyExtensions;
	}

	/**
	 * @param easyExtensions
	 *           the easyExtensions to set
	 */
	public void setEasyExtensions(final List<EasyExtension> easyExtensions)
	{
		this.easyExtensions = easyExtensions;
	}

	/**
	 * @return the scriptingLanguagesService
	 */
	public ScriptingLanguagesService getScriptingLanguagesService()
	{
		return scriptingLanguagesService;
	}

	/**
	 * @param scriptingLanguagesService
	 *           the scriptingLanguagesService to set
	 */
	public void setScriptingLanguagesService(final ScriptingLanguagesService scriptingLanguagesService)
	{
		this.scriptingLanguagesService = scriptingLanguagesService;
	}

	/**
	 * @return the configurationService
	 */
	public ConfigurationService getConfigurationService()
	{
		return configurationService;
	}

	/**
	 * @param configurationService
	 *           the configurationService to set
	 */
	public void setConfigurationService(final ConfigurationService configurationService)
	{
		this.configurationService = configurationService;
	}

	private static class EasyForkJoinWorkerThread extends ForkJoinWorkerThread
	{
		EasyForkJoinWorkerThread(final ForkJoinPool pool)
		{
			super(pool);
			//To prevent classloader issue with JAXB
			setContextClassLoader(Thread.currentThread().getContextClassLoader());
		}
	}

}
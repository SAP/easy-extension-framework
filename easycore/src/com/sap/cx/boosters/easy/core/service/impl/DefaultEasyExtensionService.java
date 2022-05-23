/*
1 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import de.hybris.bootstrap.config.BootstrapConfigException;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.scripting.engine.ScriptingLanguagesService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.validation.constraints.NotBlank;

import org.apache.commons.lang3.StringUtils;
import org.apache.groovy.json.internal.LazyMap;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.core.convert.ConversionService;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.domain.Repository;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.EasyImportService;

import groovy.json.JsonSlurper;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import groovy.util.ResourceException;
import groovy.util.ScriptException;


public class DefaultEasyExtensionService implements EasyExtensionService
{
	private static final String LOAD_BEANS_FOR_EASY_EXTENSION = "Load beans for Easy Extension %s";

	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);

	private static final String EASY_BEANS_GROOVY = "EasyBeans.groovy";
	private static final String EASY_JSON_FILENAME = "easy.json";
	private static final String EASY_PROPERTIES_FILENAME = "easy.properties";
	private static final String EASY_IMPEX_FILENAME = "easy.impex";

	private static final boolean PULL_REPO_ENABLED = true;
	private static final boolean INIT_PROPERTIES_ENABLED = true;
	private static final boolean INIT_PROPERTIES_DISABLED = false;
	private static final boolean LOAD_BEANS_ENABLED = true;
	private static final boolean LOAD_BEANS_DISABLED = false;
	private static final boolean INIT_SCRIPTS_ENABLED = true;
	private static final boolean INIT_SCRIPTS_DISABLED = false;
	private static final boolean INIT_IMPEX_ENABLED = true;
	private static final boolean INIT_IMPEX_DISABLED = false;

	private final EasyGitService easyGitService;
	private final EasyImportService easyImportService;
	private final ConfigurationService configurationService;
	private final ScriptingLanguagesService scriptingLanguagesService;
	private final DefaultGenericDao<RepositoryModel> repositoryGenericDao;
	private final ConversionService conversionService;
	private final ModelService modelService;

	public DefaultEasyExtensionService(final EasyGitService easyGitService, final EasyImportService easyImportService,
			final ConfigurationService configurationService, final ScriptingLanguagesService scriptingLanguagesService,
			final DefaultGenericDao<RepositoryModel> repositoryGenericDao, final ConversionService conversionService,
			final ModelService modelService)
	{
		super();
		this.easyGitService = easyGitService;
		this.easyImportService = easyImportService;
		this.configurationService = configurationService;
		this.scriptingLanguagesService = scriptingLanguagesService;
		this.repositoryGenericDao = repositoryGenericDao;
		this.conversionService = conversionService;
		this.modelService = modelService;
	}

	@Override
	public boolean loadEasyExtensionsAtStartup()
	{
		return configurationService.getConfiguration().getBoolean(EasyCoreConstants.CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED,
				true);
	}

	@Override
	public void reloadEasyExtensions(final String repoCode) throws IOException
	{
		try
		{
			reloadEasyExtensions(PULL_REPO_ENABLED, INIT_PROPERTIES_ENABLED, LOAD_BEANS_ENABLED, INIT_SCRIPTS_ENABLED,
					INIT_IMPEX_ENABLED, repoCode);
		}
		catch (final GitAPIException e)
		{
			throw new IOException(String.format("Error with communicating with GIT repo(code: %s)", repoCode), e);
		}
	}

	@Override
	public synchronized void reloadEasyExtensions(final boolean pullRepo, final boolean initProperties, final boolean loadBeans,
			final boolean initScript, final boolean initImpex, final String repoCode) throws IOException, GitAPIException
	{
		final RepositoryModel repo = getRepositoryByCode(repoCode);
		if (pullRepo)
		{
			LOG.info("Pulling Easy repository...");
			final GIT_STATUS gitResult = easyGitService.pullRepo(repo.getURL(), repo.getBranch(), repo.getLocation(),
					repo.getLogin(), repo.getSecret());
			if (!GIT_STATUS.DONE.equals(gitResult))
			{
				throw new IOException(gitResult.name());
			}
		}
		if (existsRepoLocation(repo))
		{
			final Path easyExtensionsDir = Paths.get(repo.getLocation());
			final Tenant currentTenant = Registry.getCurrentTenant();
			try (final Stream<Path> stream = Files.list(easyExtensionsDir))
			{
				final var exList = stream.filter(Files::isDirectory).filter(f -> {
					try
					{
						return !Files.isHidden(f);
					}
					catch (final IOException e)
					{
						LOG.warn("skipping file: {}. Could not read", f);
						return false;
					}
				}).map(ex -> loadEasyExtension(currentTenant, ex.toFile(), initProperties, loadBeans, initImpex, initScript))
						.filter(obj -> Objects.nonNull(obj)).collect(Collectors.toList());
				updateRepository(repo, exList);
			}
		}

	}

	/**
	 *
	 */
	private boolean existsRepoLocation(final RepositoryModel repo)
	{
		boolean existed = true;
		final String location = repo.getLocation();
		if (StringUtils.isBlank(location) || !Files.exists(Paths.get(location)))
		{
			existed = false;
			// given location doesn't exist, needs to create new one.
			final File repoDir = Paths.get(easyGitService.getEasyExtensionsRootDir(), sanitizeName(repo.getCode())).toFile();
			repoDir.mkdirs();
			final String absLocation = repoDir.getAbsolutePath();
			repo.setLocation(absLocation);
			modelService.save(repoDir);
		}
		return existed;
	}

	/**
	 * Updates DB with all new detected {@link EasyExtensionModel} in repository folder.
	 */
	private void updateRepository(final RepositoryModel repo, final List<EasyExtension> exList)
	{
		modelService.removeAll(repo.getExtensions());
		final Set<EasyExtensionModel> mExSet = exList.stream().map(e -> {
			final EasyExtensionModel em = modelService.create(EasyExtensionModel.class);
			em.setName(e.getName());
			em.setVersion(e.getVersion());
			em.setPath(e.getPath());
			em.setInit(e.getInit());
			em.setGroovyMainPath(e.getGroovyMainPath());
			em.setGroovyTestPath(e.getGroovyTestPath());
			em.setRepository(repo);
			return em;
		}).collect(Collectors.toSet());

		modelService.saveAll(mExSet);
		repo.setExtensions(mExSet);
		modelService.save(repo);
	}

	private EasyExtension loadEasyExtension(final Tenant tenant, final File easyExtensionDir, final boolean initProperties,
			final boolean loadBeans, final boolean initImpex, final boolean initScript)
	{
		//As the method runs on its own thread, we need to activate the tenant first
		try
		{
			Registry.setCurrentTenant(tenant);
			JaloSession.getCurrentSession().activate();
			return loadEasyExtension(easyExtensionDir, initProperties, loadBeans, initImpex, initScript);
		}
		catch (final IOException e)
		{
			LOG.warn(String.format("could not read extensions from directory %s", easyExtensionDir), e);
		}
		finally
		{
			JaloSession.deactivate();
			JaloSession.getCurrentSession().close();
			Registry.unsetCurrentTenant();
		}
		return null;

	}

	private EasyExtension loadEasyExtension(final File easyExtensionDir, final boolean initProperties, final boolean loadBeans,
			final boolean initImpex, final boolean initScript) throws IOException
	{
		final File easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
		if (!easyExtensionJsonFile.exists() || !easyExtensionJsonFile.isFile())
		{
			final String message = String.format("Loading Easy Extension %s failed. File 'easy.json' is missing.",
					easyExtensionDir.getAbsolutePath());
			LOG.info(message);
			throw new IOException(message);
		}
		LOG.debug("Loading Easy Extension {}", easyExtensionDir.getName());
		final Instant start = Instant.now();
		final JsonSlurper jsonSlurper = new JsonSlurper();
		final LazyMap easyJsonMap = (LazyMap) jsonSlurper.parse(easyExtensionJsonFile);

		final EasyExtension easyExtension = EasyExtension.builder().withName((String) easyJsonMap.get("name"))
				.withVersion((String) easyJsonMap.get("version")).withPath(easyExtensionDir.getAbsolutePath())
				.withInit((String) easyJsonMap.get("init")).withGroovyMainPath((String) easyJsonMap.get("groovy_main_path"))
				.withGroovyTestPath((String) easyJsonMap.get("groovy_test_path")).build();

		try
		{
			initExtension(easyExtension, initProperties, loadBeans, initImpex, initScript);
		}
		catch (final Exception e)
		{
			LOG.error("Error initializing Easy Extension {}", easyExtensionDir.getName(), e);
		}

		final Instant end = Instant.now();
		final Duration timeElapsed = Duration.between(start, end);
		LOG.debug("Easy Extension {} loaded in {} ms", easyExtensionDir.getName(), timeElapsed.toMillis());
		return easyExtension;
	}

	private void initExtension(final EasyExtension easyExtension, final boolean initProperties, final boolean loadBeans,
			final boolean initImpex, final boolean initScript)
			throws IllegalArgumentException, IllegalAccessException, NoSuchFieldException, SecurityException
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

	private void loadBeans(final EasyExtension easyExtension, final boolean loadBeans)
			throws IllegalArgumentException, IllegalAccessException, NoSuchFieldException, SecurityException
	{
		if (!loadBeans)
		{
			return;
		}

		final Field f = ContextLoader.class.getDeclaredField("currentContextPerThread");
		f.setAccessible(true);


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
		if (!easyApplicationContextIncludeEnabled)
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

		return streamEasyApplicationContextIncludeList.anyMatch(name -> name.equals(myApplicationName));
	}

	private void loadBeans(final EasyExtension easyExtension, final ApplicationContext applicationContext)
	{
		if (!Files.exists(Paths.get(easyExtension.getGroovySrcExtensionPath(), EASY_BEANS_GROOVY)))
		{
			LOG.warn("Loading beans for Easy Extension '{}' failed. File '{}' is missing in directory: {}", easyExtension.getName(),
					EASY_BEANS_GROOVY, easyExtension.getGroovySrcExtensionPath());
			return;
		}

		LOG.debug(String.format("Loading beans for web application %s and Easy Extension %s...",
				applicationContext.getApplicationName(), easyExtension.getName()));

		loadBeansWithGroovyEngine(easyExtension, applicationContext);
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
			engine.loadScriptByName(EASY_BEANS_GROOVY);
			engine.run(EASY_BEANS_GROOVY, binding);

			final Instant end = Instant.now();
			final Duration timeElapsed = Duration.between(start, end);
			LOG.debug("Easy Extension {} beans loaded in {} ms", easyExtension.getName(), timeElapsed.toMillis());
		}
		catch (final IOException | ResourceException | ScriptException e)
		{
			LOG.error(String.format(LOAD_BEANS_FOR_EASY_EXTENSION, easyExtension.getName()) + " failed.", e);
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
			LOG.error("Init Easy Extension {} failed. File '{}' is missing.", easyExtension.getName(), initRelativeFilePath);
			return;
		}



		LOG.info("Initializing Easy Extension {}...", easyExtension.getName());
		final Instant start = Instant.now();

		GroovyScriptEngine engine;
		try
		{
			engine = new GroovyScriptEngine(easyExtension.getGroovySrcExtensionPath());

			final Binding binding = new Binding();
			binding.setVariable("spring", de.hybris.platform.core.Registry.getApplicationContext());
			binding.setVariable("out", System.out);
			binding.setVariable("err", System.err);

			engine.run(initRelativeFilePath, binding);

			final Instant end = Instant.now();
			final Duration timeElapsed = Duration.between(start, end);
			LOG.debug("Easy Extension {} initialized in {} ms", easyExtension.getName(), timeElapsed.toMillis());
		}
		catch (final IOException | ResourceException | ScriptException e)
		{
			LOG.error("Init Easy Extension {} failed", easyExtension.getName(), e);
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
	 * @return the easyImportService
	 */
	public EasyImportService getEasyImportService()
	{
		return easyImportService;
	}

	/**
	 * @return the scriptingLanguagesService
	 */
	public ScriptingLanguagesService getScriptingLanguagesService()
	{
		return scriptingLanguagesService;
	}

	/**
	 * @return the configurationService
	 */
	public ConfigurationService getConfigurationService()
	{
		return configurationService;
	}

	@Override
	public List<Repository> getRepositories()
	{
		final List<RepositoryModel> repos = this.repositoryGenericDao.find();
		return repos.stream().map(m -> conversionService.convert(m, Repository.class)).collect(Collectors.toList());
	}

	protected String sanitizeName(@NotBlank
	final String input)
	{
		return StringUtils.substring(
				Optional.ofNullable(input).map(i -> i.replaceAll("[^A-Za-z0-9]", "")).orElse(UUID.randomUUID().toString()), 0, 10);
	}

	@Override
	public void updateRepository(final String code) throws NoSuchElementException, IOException
	{
		final RepositoryModel repo = getRepositoryByCode(code);
		// validate location
		existsRepoLocation(repo);
		// then pull repository anyway as it is update action on repository
		GIT_STATUS result;
		try
		{
			result = easyGitService.pullRepo(repo.getURL(), repo.getBranch(), repo.getLocation(), repo.getLogin(), repo.getSecret());
		}
		catch (final GitAPIException e1)
		{
			throw new IOException(e1);
		}
		if (GIT_STATUS.DONE.equals(result))
		{
			try
			{
				reloadEasyExtensions(PULL_REPO_ENABLED, INIT_PROPERTIES_DISABLED, LOAD_BEANS_DISABLED, INIT_SCRIPTS_DISABLED,
						INIT_IMPEX_DISABLED, code);
			}
			catch (final GitAPIException e)
			{
				throw new IOException(e);
			}
		}
	}

	/**
	 * wrapping boilerplate check for repo code in method.
	 */
	protected RepositoryModel getRepositoryByCode(final String code)
	{
		final List<RepositoryModel> repoList = repositoryGenericDao.find(Map.of(RepositoryModel.CODE, code));
		final Optional<RepositoryModel> r = repoList.stream().findFirst();
		if (r.isEmpty())
		{
			throw new NoSuchElementException(String.format("repository with code: %s does not exist", code));
		}

		return r.get();
	}
}
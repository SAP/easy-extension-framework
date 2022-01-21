/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import de.hybris.bootstrap.config.BootstrapConfigException;
import de.hybris.platform.util.Config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Properties;

import org.apache.groovy.json.internal.LazyMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.ApplicationContext;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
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
	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyExtensionService.class);

	private static final String EASY_JSON_FILENAME = "easy.json";
	private static final String EASY_PROPERTIES_FILENAME = "easy.properties";
	private static final String EASY_IMPEX_FILENAME = "easy.impex";

	private EasyGitService easyGitService;
	private EasyImportService easyImportService;
	private List<EasyExtension> easyExtensions;

	private GroovyScriptEngine engine;
	private ApplicationContext applicationContext;

	@Override
	public GroovyScriptEngine getGroovyScriptEngine() throws Exception
	{
		if (easyExtensions == null)
		{
			reloadEasyExtensions();
		}

		return engine;
	}

	@Override
	/**
	 * Reload easy extensions: pull the extensions from the repository, initialize the properties, execute Init Groovy
	 * script and initialize easy ImpEx file
	 */
	public synchronized void reloadEasyExtensions() throws Exception
	{
		reloadEasyExtensions(true, true, true, true);
	}

	public synchronized void reloadEasyBeans() throws Exception
	{
		reloadEasyExtensions(false, false, true, false);
	}

	@Override
	public synchronized void reloadEasyExtensions(final boolean pullRepo, final boolean initProperties, final boolean initScript,
			final boolean initImpex) throws Exception
	{
		if (pullRepo)
		{
			LOG.info("Pulling Easy repository...");
			easyGitService.pullRepo(easyGitService.getEasyExtensionsDir());
		}

		final File easyExtensionsDir = new File(easyGitService.getEasyExtensionsDir());
		easyExtensions = new ArrayList<EasyExtension>();

		for (final File easyExtension : easyExtensionsDir.listFiles())
		{
			loadEasyExtension(easyExtension, initProperties, initScript, initImpex);
		}

		final String[] easyGroovySrcExtensionsPaths = new String[easyExtensions.size()];
		for (int i = 0; i < easyExtensions.size(); i++)
		{

			final EasyExtension easyExtension = easyExtensions.get(i);
			String groovySrcExtensionPath = easyExtension.getPath();
			final String groovyMainPath = easyExtension.getGroovyMainPath();

			if (groovyMainPath != null && !groovyMainPath.contentEquals(""))
			{
				groovySrcExtensionPath = groovySrcExtensionPath + File.separator + groovyMainPath;
			}

			easyGroovySrcExtensionsPaths[i] = groovySrcExtensionPath;
			LOG.info("[" + easyExtension.getName() + "] Add Groovy source extension path " + groovySrcExtensionPath);
		}

		engine = new GroovyScriptEngine(easyGroovySrcExtensionsPaths);
	}

	@Override
	public synchronized void loadEasyExtension(final File easyExtensionDir) throws Exception
	{
		loadEasyExtension(easyExtensionDir, true, true, true);
	}

	@Override
	public synchronized void loadEasyExtension(final File easyExtensionDir, final boolean initProperties, final boolean initScript,
			final boolean initImpex) throws Exception
	{
		if (!easyExtensionDir.exists() || !easyExtensionDir.isDirectory())
		{
			LOG.debug("Loading Easy Extension " + easyExtensionDir.getAbsolutePath() + " failed. The path is not a directory.");
			return;
		}

		final File easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
		if (!easyExtensionJsonFile.exists() || !easyExtensionJsonFile.isFile())
		{
			LOG.debug("Loading Easy Extension " + easyExtensionDir.getAbsolutePath() + " failed. File 'easy.json' is missing.");
			return;
		}

		LOG.info("Loading Easy Extension " + easyExtensionDir.getName());

		final EasyExtension easyExtension = new EasyExtension();
		final JsonSlurper jsonSlurper = new JsonSlurper();
		final LazyMap easyJsonMap = (LazyMap) jsonSlurper.parse(easyExtensionJsonFile);

		easyExtension.setName((String) easyJsonMap.get("name"));
		easyExtension.setVersion((String) easyJsonMap.get("version"));
		easyExtension.setPath(easyExtensionDir.getAbsolutePath());
		easyExtension.setInit((String) easyJsonMap.get("init"));
		easyExtension.setGroovyMainPath((String) easyJsonMap.get("groovy_main_path"));
		easyExtension.setGroovyTestPath((String) easyJsonMap.get("groovy_test_path"));

		easyExtensions.add(easyExtension);

		initExtension(easyExtension, initProperties, initScript, initImpex);
	}

	private void initExtension(final EasyExtension easyExtension, final boolean initProperties, final boolean initScript,
			final boolean initImpex) throws Exception
	{
		initProperties(easyExtension, initProperties);
		loadBeans(easyExtension, false);
		initScript(easyExtension, initScript);
		initImpEx(easyExtension, initImpex);
	}

	private void initProperties(final EasyExtension easyExtension, final boolean initProperties)
	{
		if (!initProperties)
		{
			return;
		}

		final String file = easyExtension.getPath() + File.separator + EASY_PROPERTIES_FILENAME;
		final File propertiesFile = new File(file);

		if (!propertiesFile.exists())
		{
			return;
		}

		final Properties envProps = new Properties();
		loadProperties(envProps, propertiesFile);

		for (final Entry<Object, Object> envProp : envProps.entrySet())
		{
			Config.setParameter((String) envProp.getKey(), (String) envProp.getValue());
		}

	}

	private static void loadProperties(final Properties props, final File resource)
	{
		try
		{
			if (!resource.exists())
			{
				throw new BootstrapConfigException("Can not load properties from " + resource.getAbsolutePath());
			}
			InputStream inpuStream = null;
			try
			{
				inpuStream = new FileInputStream(resource);
				try (InputStreamReader reader = new InputStreamReader(inpuStream))
				{
					props.load(reader);
				}
			}
			finally
			{
				if (inpuStream != null)
				{
					inpuStream.close();
				}
			}
		}
		catch (final IOException e)
		{
			throw new BootstrapConfigException("Can not load properties from " + resource.getAbsolutePath(), e);
		}
	}

	private void loadBeans(final EasyExtension easyExtension, final boolean loadBeans)
	{
		if (!loadBeans)
		{
			return;
		}

		final File beansFile = new File(easyExtension.getPath() + File.separator + "EasyBeans.groovy");
		if (!beansFile.exists())
		{
			LOG.info("Init Easy Extension " + easyExtension.getName() + " failed. File 'easy.beans' is missing.");
			return;
		}

		LOG.info("Load beans for Easy Extension " + easyExtension.getName() + "...");

		final GroovyBeanDefinitionReader reader = new GroovyBeanDefinitionReader(
				(BeanDefinitionRegistry) de.hybris.platform.core.Registry.getApplicationContext());

		reader.loadBeanDefinitions("file:" + beansFile.getAbsolutePath());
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

		final File initFile = new File(easyExtension.getPath() + File.separator + initRelativeFilePath);
		if (!initFile.exists())
		{
			LOG.error("Init Easy Extension " + easyExtension.getName() + " failed. File '" + initRelativeFilePath + "' is missing.");
			return;
		}



		LOG.info("Initializing Easy Extension " + easyExtension.getName() + "...");
		GroovyScriptEngine engine;
		try
		{
			engine = new GroovyScriptEngine(easyExtension.getPath());

			final Binding binding = new Binding();
			binding.setVariable("spring", getApplicationContext());
			binding.setVariable("out", System.out);
			binding.setVariable("err", System.err);

			final Map easyResults = (Map) engine.run(initRelativeFilePath, binding);

			LOG.info("Easy Extension " + easyExtension.getName() + " initialized");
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
	 * @return the applicationContext
	 */
	public ApplicationContext getApplicationContext()
	{
		return applicationContext;
	}

	/**
	 * @param applicationContext
	 *           the applicationContext to set
	 */
	public void setApplicationContext(final ApplicationContext applicationContext)
	{
		this.applicationContext = applicationContext;
	}

}
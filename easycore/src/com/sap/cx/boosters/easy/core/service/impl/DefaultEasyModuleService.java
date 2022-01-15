/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.apache.groovy.json.internal.LazyMap;
import org.apache.log4j.Logger;

import com.sap.cx.boosters.easy.core.domain.EasyModule;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.EasyModuleService;

import groovy.json.JsonSlurper;
import groovy.lang.Binding;
import groovy.util.GroovyScriptEngine;
import groovy.util.ResourceException;
import groovy.util.ScriptException;


public class DefaultEasyModuleService implements EasyModuleService
{
	private static final String EASY_MODULES_SUB_DIR = "easy_modules";
	private static final String EASY_JSON_FILENAME = "easy.json";
	private static final Logger LOG = Logger.getLogger(DefaultEasyModuleService.class);
	private EasyGitService easyGitService;

	private List<EasyModule> easyModules;
	private GroovyScriptEngine engine;

	@Override
	public GroovyScriptEngine getGroovyScriptEngine() throws Exception
	{
		if (easyModules == null)
		{
			reloadEasyModules();
		}

		return engine;
	}

	@Override
	public synchronized void reloadEasyModules() throws Exception
	{
		easyGitService.pullRepo(easyGitService.getEasyModulesDir());
		final File easyModulesDir = new File(easyGitService.getEasyModulesDir());
		easyModules = new ArrayList<EasyModule>();

		for (final File easyModule : easyModulesDir.listFiles())
		{
			loadModule(easyModule);
		}

		final String[] easyModulesPaths = new String[easyModules.size()];
		for (int i = 0; i < easyModules.size(); i++)
		{
			final EasyModule easyModule = easyModules.get(i);
			easyModulesPaths[i] = easyModule.getPath();
		}

		engine = new GroovyScriptEngine(easyModulesPaths);
	}

	@Override
	public synchronized void loadModule(final File easyModuleDir) throws Exception
	{
		if (!easyModuleDir.exists() || !easyModuleDir.isDirectory())
		{
			LOG.debug("Loading Easy Module " + easyModuleDir.getAbsolutePath() + " failed. The path is not a directory.");
			return;
		}

		final File easyModuleJsonFile = new File(easyModuleDir, EASY_JSON_FILENAME);
		if (!easyModuleJsonFile.exists() || !easyModuleJsonFile.isFile())
		{
			LOG.info("Loading Easy Module " + easyModuleDir.getAbsolutePath() + " failed. File 'easy.json' is missing.");
			return;
		}

		LOG.info("Loading Easy Module " + easyModuleDir.getName());

		final EasyModule easyModule = new EasyModule();
		easyModule.setPath(easyModuleDir.getAbsolutePath());
		final JsonSlurper jsonSlurper = new JsonSlurper();
		final LazyMap easyJsonMap = (LazyMap) jsonSlurper.parse(easyModuleJsonFile);
		easyModule.setName((String) easyJsonMap.get("name"));
		easyModule.setVersion((String) easyJsonMap.get("version"));
		easyModule.setInit((String) easyJsonMap.get("init"));

		easyModules.add(easyModule);

		initModule(easyModule);
	}

	private void initModule(final EasyModule easyModule) throws ResourceException, ScriptException
	{
		final String initRelativeFilePath = easyModule.getInit();
		if (initRelativeFilePath == null || initRelativeFilePath.equals(""))
		{
			return;
		}

		final File initFile = new File(easyModule.getPath() + File.separator + initRelativeFilePath);
		if (!initFile.exists())
		{
			LOG.info("Init Easy Module " + easyModule.getName() + "Failed. File '" + initRelativeFilePath + "' is missing.");
			return;
		}

		final Binding binding = new Binding();
		binding.setVariable("spring", de.hybris.platform.core.Registry.getApplicationContext());
		binding.setVariable("out", System.out);
		binding.setVariable("err", System.err);
		engine.run(initRelativeFilePath, binding);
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


}
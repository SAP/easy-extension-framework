/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easy.core.service.EasyModuleService;

import groovy.util.GroovyScriptEngine;


public class DefaultEasyModuleService implements EasyModuleService
{
	private static final String EASY_MODULES_SUB_DIR = "easy_modules";;
	private static final Logger LOG = Logger.getLogger(DefaultEasyModuleService.class);
	private List<String> easyModulesPaths;

	private EasyGitService easyGitService;


	@Override
	public GroovyScriptEngine getGroovyScriptEngine() throws Exception
	{
		if (easyModulesPaths == null)
		{
			reloadEasyModules();
		}

		return new GroovyScriptEngine(easyModulesPaths.toArray(new String[easyModulesPaths.size()]));
	}

	@Override
	public void reloadEasyModules() throws Exception
	{
		easyGitService.pullRepo(easyGitService.getEasyModulesDir());
		final File easyModulesDir = new File(easyGitService.getEasyModulesDir());
		easyModulesPaths = new ArrayList<String>();

		for (final File easyModule : easyModulesDir.listFiles())
		{
			if (easyModule.isDirectory())
			{
				LOG.info("Adding Easy Module " + easyModule.getAbsolutePath());
				easyModulesPaths.add(easyModule.getAbsolutePath());
			}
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


}
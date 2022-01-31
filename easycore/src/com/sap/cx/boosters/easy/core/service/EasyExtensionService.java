/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.File;
import java.util.List;

import org.springframework.context.ApplicationContext;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;

import groovy.util.GroovyScriptEngine;


public interface EasyExtensionService
{
	GroovyScriptEngine getGroovyScriptEngine() throws Exception;

	void reloadEasyExtensions() throws Exception;

	void reloadEasyBeans() throws Exception;

	void reloadEasyExtensions(boolean pullRepo, boolean initProperties, boolean initScript, boolean initImpex) throws Exception;

	void loadEasyExtension(File easyExtension) throws Exception;

	void loadEasyExtension(File easyExtensionDir, boolean initProperties, boolean initScript, boolean initImpex) throws Exception;

	void setApplicationContext(final ApplicationContext applicationContext);

	List<EasyExtension> getEasyExtensions();

}
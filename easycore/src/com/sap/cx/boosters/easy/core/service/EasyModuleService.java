/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import groovy.util.GroovyScriptEngine;


public interface EasyModuleService
{
	GroovyScriptEngine getGroovyScriptEngine() throws Exception;

	void reloadEasyModules() throws Exception;

}
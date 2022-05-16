/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.util.List;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.domain.Repository;


public interface EasyExtensionService
{

	boolean loadEasyExtensionsAtStartup();

	void reloadEasyExtensions(String secret) throws Exception;

	void reloadEasyExtensions(boolean pullRepo, boolean initProperties, boolean loadBeans, boolean initImpex, boolean initScript,
			String secret) throws Exception;

	List<EasyExtension> getEasyExtensions();

	List<Repository> getRepositories();

}
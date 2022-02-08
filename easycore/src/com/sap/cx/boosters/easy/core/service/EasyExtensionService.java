/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.File;
import java.util.List;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;

public interface EasyExtensionService
{

	void reloadEasyExtensions() throws Exception;

	void reloadEasyBeans() throws Exception;

	void reloadEasyExtensions(boolean pullRepo, boolean initProperties, boolean loadBeans, boolean initImpex, boolean initScript)
			throws Exception;

	void loadEasyExtension(File easyExtensionDir, boolean initProperties, boolean loadBeans, boolean initImpex, boolean initScript)
			throws Exception;

	void loadEasyExtension(File easyExtension) throws Exception;

	List<EasyExtension> getEasyExtensions();

}
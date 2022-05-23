/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;

import org.eclipse.jgit.api.errors.GitAPIException;

import com.sap.cx.boosters.easy.core.domain.Repository;


public interface EasyExtensionService
{

	boolean loadEasyExtensionsAtStartup();

	void reloadEasyExtensions(String repoCode) throws IOException, GitAPIException;

	void reloadEasyExtensions(boolean pullRepo, boolean initProperties, boolean loadBeans, boolean initImpex, boolean initScript,
			final String repoCode) throws IOException, GitAPIException;

	List<Repository> getRepositories();

	void updateRepository(String code) throws NoSuchElementException, IOException;

}
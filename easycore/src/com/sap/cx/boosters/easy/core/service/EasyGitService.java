/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.IOException;

import org.eclipse.jgit.api.errors.GitAPIException;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;


public interface EasyGitService
{
	/**
	 * Pulls Repository based on configuration data stored in {@link RepositoryModel}
	 *
	 * @param repo
	 *           repository model configuration
	 */
	GIT_STATUS pullRepo(RepositoryModel repo) throws IOException, GitAPIException;

	GIT_STATUS pullRepo(String repoURL, String repoBranch, String destFolder, String userId, String secret)
			throws IOException, GitAPIException;

	/**
	 * Root repository list directory. each repository should have their own sub-directory created and stored extensions
	 * there.
	 */
	String getEasyExtensionsRootDir();

	/**
	 * Validates repository configuration and check if it is possible to connect and pull data from remote. For token
	 * only authentication it is not required to set login. make it blank.
	 *
	 * @author i303764 Pawel.Wolanski@sap.com
	 *
	 * @param repoURL
	 *           repository URL
	 * @param repoBranch
	 *           repository branch
	 * @param userId
	 *           user id for logging
	 * @param secret
	 *           secret used for authentication
	 */
	GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret)
			throws IOException, GitAPIException;
}
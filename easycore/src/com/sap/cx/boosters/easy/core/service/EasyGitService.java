/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.IOException;

import org.eclipse.jgit.api.errors.GitAPIException;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import org.eclipse.jgit.api.Git;

/**
 * Performs the git operations on a git repository
 */
public interface EasyGitService {

	/**
	 * Pulls Repository based on configuration data stored in {@link RepositoryModel}
	 *
	 * @param repo
	 *           repository model configuration
	 */
	GIT_STATUS pullRepo(RepositoryModel repo) throws EasyCoreException;

	GIT_STATUS pullRepo(String repoURL, String repoBranch, String destFolder, String userId, String secret)
			throws EasyCoreException;

	/**
	 * Returns {@link Git} instance only when contains repository URL is in remote list.
	 *
	 * @param repoURL    searched URL in remote urls
	 * @param branch     the branch in the repository
	 * @param destFolder directory where Git repository is looked for
	 *
	 * @return returns {@link Git} instance if exists and matches URL from repository URL.
	 */
	Git getRepo(String repoURL, String branch, String destFolder) throws EasyCoreException;

	/**
	 * Returns the commit id of the checked-out repository branch
	 *
	 * @param destFolder directory where Git repository is looked for
	 *
	 * @return the commit id of the checked-out repository branch.
	 */
	String getCommitId(String destFolder);

	/**
	 * Root repository list directory. each repository should have their own sub-directory created and stored extensions
	 * there.
	 */
	String getEasyExtensionsRootDir();

	/**
	 * Validates repository configuration and check if it is possible to connect and pull data from remote. For token
	 * only authentication it is not required to set login. make it blank.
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
			throws EasyCoreException;


}

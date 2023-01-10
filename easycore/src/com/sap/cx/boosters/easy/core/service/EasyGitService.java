/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import org.eclipse.jgit.api.Git;

/**
 * Performs the git operations on a git repository
 */
public interface EasyGitService {

    /**
     * Pulls Repository based on configuration data stored in {@link EasyGitRepositoryModel}
     *
     * @param repo repository model configuration
     *
     * @return the git status
     *
     * @throws EasyCoreException the easy core exception
     */
    GIT_STATUS pullRepo(EasyGitRepositoryModel repo) throws EasyCoreException;

    /**
     * Pull repo git status.
     *
     * @param repoURL    the repo url
     * @param repoBranch the repo branch
     * @param destFolder the dest folder
     * @param userId     the user id
     * @param secret     the secret
     *
     * @return the git status
     *
     * @throws EasyCoreException the easy core exception
     */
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
     *
     * @throws EasyCoreException the easy core exception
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
     *
     * @return the easy extensions root dir
     */
    String getEasyExtensionsRootDir();

    /**
     * Validates repository configuration and check if it is possible to connect and pull data from remote. For token
     * only authentication it is not required to set login. make it blank.
     *
     * @param repoURL    repository URL
     * @param repoBranch repository branch
     * @param userId     user id for logging
     * @param secret     secret used for authentication
     *
     * @return the git status
     *
     * @throws EasyCoreException the easy core exception
     */
    GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret)
            throws EasyCoreException;


}

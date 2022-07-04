/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.IOException;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import org.eclipse.jgit.api.errors.GitAPIException;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;

/**
 * Performs the git operations on a git repository
 */
public interface EasyGitService {

    /**
     * Pulls a pre-configured remote git repository to a local directory
     *
     * @param destFolder the local directory to which the repository will pull
     * @param secret     the secret for the git repository
     * @return the status of the git pull operation
     * @throws EasyCoreException for any error during the execution of git pull operation
     */
    GIT_STATUS pullRepo(String destFolder, String secret) throws EasyCoreException;

    /**
     * Pulls a specified remote git repository to a local directory
     *
     * @param repoURL    the git repository URL
     * @param repoBranch the git repository branch
     * @param destFolder the local directory to which the repository will pull
     * @param userId     the user id for the git repository
     * @param secret     the secret for the git repository
     * @return the status of the git pull operation
     * @throws EasyCoreException for any error during the execution of git pull operation
     */
    GIT_STATUS pullRepo(String repoURL, String repoBranch, String destFolder, String userId, String secret)
            throws EasyCoreException;

    /**
     * Retrieves the easy extension directory from the git repository
     *
     * @return the easy extension directory
     */
    String getEasyExtensionsDir();

    /**
     * Validates repository configuration and check if it is possible to connect and pull data from remote.
     *
     * @param repoURL    the git repository URL
     * @param repoBranch the git repository branch
     * @param userId     the user id for the git repository
     * @param secret     the secret for the git repository
     * @return the validation status of the git repository
     * @throws EasyCoreException for any error while validating the git repository
     */
    GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret)
            throws EasyCoreException;
}
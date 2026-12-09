/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.git;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.transport.CredentialsProvider;

import java.util.List;

/**
 * Performs the git operations on a git repository
 */
public interface EasyGitService {

    /**
     * Pulls Repository based on configuration data stored in {@link EasyGitRepositoryModel}
     *
     * @param repo repository model configuration
     * @return the git status
     * @throws EasyCoreException the easy core exception
     */
    GIT_STATUS pullRepo(EasyGitRepositoryModel repo) throws EasyCoreException;

    /**
     * Returns {@link Git} instance only when contains repository URL is in remote list.
     *
     * @param repoURL        searched URL in remote urls
     * @param branch         the branch in the repository
     * @param destFolder     directory where Git repository is looked for
     * @param authentication the credentials provider
     * @return returns {@link Git} instance if exists and matches URL from repository URL.
     * @throws EasyCoreException the easy core exception
     */
    Git getRepo(String repoURL, String branch, String destFolder, CredentialsProvider authentication) throws EasyCoreException;

    /**
     * Returns the commit id of the checked-out repository branch
     *
     * @param destFolder directory where Git repository is looked for
     * @return the commit id of the checked-out repository branch.
     */
    String getCommitId(String destFolder);

    /**
     * Validates repository configuration and check if it is possible to connect and pull data from remote. For token
     * only authentication it is not required to set login. make it blank.
     *
     * @param repoURL    repository URL
     * @param repoBranch repository branch
     * @param userId     user id for logging
     * @param secret     secret used for authentication
     * @return the git status
     */
    GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret);

    /**
     * Clones the repository at the given release tag/ref into the repository location, using the provided
     * credentials when present (otherwise treated as a public repository). The directory is recreated to
     * guarantee a clean checkout of the requested release (tags are immutable).
     *
     * @param repoURL      the git repository URL
     * @param release      the release tag/ref to check out
     * @param repoLocation the relative repository location on disk
     * @param userId       the user id for authentication (may be blank for public repositories)
     * @param secret       the secret/token for authentication (may be blank for public repositories)
     * @return the git status
     * @throws EasyCoreException the easy core exception
     */
    GIT_STATUS pullRelease(final String repoURL, final String release, final String repoLocation,
                           final String userId, final String secret) throws EasyCoreException;

    /**
     * Lists the tags (release refs) published by a git repository, using the provided credentials when
     * present (otherwise treated as a public repository).
     *
     * @param repoURL the git repository URL
     * @param userId  the user id for authentication (may be blank for public repositories)
     * @param secret  the secret/token for authentication (may be blank for public repositories)
     * @return the tag names (short, without the {@code refs/tags/} prefix), newest-name first
     * @throws EasyCoreException the easy core exception
     */
    List<String> listRemoteTags(final String repoURL, final String userId, final String secret) throws EasyCoreException;


}

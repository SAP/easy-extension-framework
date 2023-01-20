/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.git.EasyGitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The implementation of {@link EasyRepositoryProvider} for a git repository
 */
public class EasyGitRepositoryProvider implements EasyRepositoryProvider {
    /**
     * The logger constant for {@link EasyGitRepositoryProvider}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyGitRepositoryProvider.class);

    /**
     * The instance of {@link EasyGitService}
     */
    private EasyGitService easyGitService;

    @Override
    public <T> void getLatestFromRepository(T repository) throws EasyCoreException {
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repository;
        LOG.debug("Getting latest for git repository '{}' remote.", gitRepository.getCode());
        EasyCoreConstants.GIT_STATUS result = easyGitService.pullRepo(gitRepository);
        if (!EasyCoreConstants.GIT_STATUS.DONE.equals(result)) {
            throw new EasyCoreException("Cannot update easy repository to latest from git repository.");
        }
        LOG.debug("Git Repository '{}' is successfully updated with latest version from remote.",
                gitRepository.getCode());
    }

    @Override
    public <T> void validateRepository(T repository) throws EasyCoreException {
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repository;
        LOG.debug("Validating git repository '{}'", gitRepository.getCode());
        final EasyCoreConstants.GIT_STATUS result = easyGitService.validate(gitRepository.getUrl(), gitRepository.getBranch(), gitRepository.getLogin(),
                gitRepository.getSecret());
        if (!EasyCoreConstants.GIT_STATUS.DONE.equals(result)) {
            throw new EasyCoreException("Git repository validation failed.");
        }
        LOG.debug("Git Repository '{}' is a valid repository.", gitRepository.getCode());
    }

    @Override
    public String getRepositoryVersion(String location) {
        return easyGitService.getCommitId(location);
    }

    /**
     * Sets easy git service.
     *
     * @param easyGitService the easy git service
     */
    public void setEasyGitService(EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }
}

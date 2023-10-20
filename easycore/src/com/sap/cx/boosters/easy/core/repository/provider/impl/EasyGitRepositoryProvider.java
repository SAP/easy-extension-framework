/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.git.EasyGitService;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.codec.digest.MessageDigestAlgorithms;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.util.DigestUtils;

import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The implementation of {@link EasyRepositoryProvider} for a git repository
 */
public class EasyGitRepositoryProvider implements EasyRepositoryProvider, InitializingBean {
    /**
     * The logger constant for {@link EasyGitRepositoryProvider}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyGitRepositoryProvider.class);

    /**
     * The constant REPOSITORY_HASH_PROPERTY_KEY_PREFIX
     */
    public static final String REPOSITORY_HASH_PROPERTY_KEY_PREFIX = "easy.repository.checkhash.repo";

    /**
     * The constant REPOSITORY_HASH_PROPERTY_KEY_PATTERN
     */
    public static final String REPOSITORY_HASH_PROPERTY_KEY_PATTERN = "easy.repository.checkhash.repo.%s.hash";

    /**
     * The instance for Configured repository hashes
     */
    private static final Map<String, String> CONFIGURED_REPOSITORY_HASHES = new ConcurrentHashMap<>();

    /**
     * The instance of {@link EasyGitService}
     */
    private EasyGitService easyGitService;

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    private EasyConfigurationHelper easyConfigurationHelper;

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
    public <T> void repositoryExists(T repository) throws EasyCoreException {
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

    @Override
    public <T> String calculateRepositoryHash(T repository) throws EasyCoreException {
        if (easyConfigurationHelper.isEasyRepositoryCheckHashEnabled()) {
            EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repository;
            try {
                return getHashForGitRepositoryModel(gitRepository);
            } catch (NoSuchAlgorithmException exception) {
                throw new EasyCoreException("Error occurred while calculating has for repository", exception);
            }
        } else {
            return null;
        }
    }

    private String getHashForGitRepositoryModel(EasyGitRepositoryModel model) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance(MessageDigestAlgorithms.SHA_256);

        updateMessageDigestForString(md, model.getCode());
        updateMessageDigestForString(md, model.getName());
        updateMessageDigestForString(md, model.getUrl());
        updateMessageDigestForString(md, model.getBranch());
        updateMessageDigestForString(md, model.getLogin());
        updateMessageDigestForString(md, model.getSecret());
        updateMessageDigestForString(md, BooleanUtils.toStringTrueFalse(model.getValidated()));

        return DigestUtils.md5DigestAsHex(md.digest());
    }

    private void updateMessageDigestForString(MessageDigest md, String value) {
        if (null != value) {
            md.update(value.getBytes(Charset.defaultCharset()));
        }
    }

    @Override
    public <T> boolean isRepositoryHashValid(T repository) {
        if (easyConfigurationHelper.isEasyRepositoryCheckHashEnabled()) {
            EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repository;
            String key = String.format(REPOSITORY_HASH_PROPERTY_KEY_PATTERN, gitRepository.getCode());
            if (CONFIGURED_REPOSITORY_HASHES.containsKey(key)) {
                try {
                    String calculatedRepositoryHash = this.calculateRepositoryHash(repository);
                    String configuredRepositoryHash = CONFIGURED_REPOSITORY_HASHES.get(key);
                    return Objects.equals(calculatedRepositoryHash, configuredRepositoryHash);
                } catch (EasyCoreException exception) {
                    LOG.error("Failed to calculate repository hash.", exception);
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }

    /**
     * Sets easy git service.
     *
     * @param easyGitService the easy git service
     */
    public void setEasyGitService(EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyConfigurationHelper(EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }

    @Override
    public void afterPropertiesSet() {
        Iterator<String> keysIterator = configurationService.getConfiguration().getKeys(REPOSITORY_HASH_PROPERTY_KEY_PREFIX);
        while (keysIterator.hasNext()) {
            String key = keysIterator.next();
            CONFIGURED_REPOSITORY_HASHES.put(key, configurationService.getConfiguration().getString(key));
        }
    }
}

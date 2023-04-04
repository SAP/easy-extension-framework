/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.git.EasyGitService;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.codec.digest.MessageDigestAlgorithms;
import org.apache.commons.lang3.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.DigestUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/**
 * The implementation of {@link EasyRepositoryProvider} for a git repository
 */
public class EasyGitRepositoryProvider implements EasyRepositoryProvider {
    /**
     * The logger constant for {@link EasyGitRepositoryProvider}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyGitRepositoryProvider.class);

    /**
     * The constant REPOSITORY_HASH_PROPERTY_KEY_PATTERN
     */
    public static final String REPOSITORY_HASH_PROPERTY_KEY_PATTERN = "easy.repository.checkhash.repo.%s.hash";

    /**
     * The constant REPOSITORY_HASH_PROPERTY_KEY_PATTERN
     */
    public static final String REPOSITORY_CHECKHASH_ENABLED = "easy.repository.checkhash.enabled";


    /**
     * The instance of {@link EasyGitService}
     */
    private EasyGitService easyGitService;

    /**
     * The instance of {@link EasyCoreHelper}
     */
    private EasyCoreHelper easyCoreHelper;

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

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

    @Override
    public <T> String calculateRepositoryHash(T repository) throws EasyCoreException {
        if (configurationService.getConfiguration().getBoolean(REPOSITORY_CHECKHASH_ENABLED, false)) {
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

    private void updateMessageDigestForString(MessageDigest md, String value){
        if(null!=value){
            md.update(value.getBytes(Charset.defaultCharset()));
        }
    }

    private String getHashForDirectory(String path) throws IOException, NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance(MessageDigestAlgorithms.SHA_256);
        traverseDirectory(path, md);
        byte[] hashBytes = md.digest();
        return DigestUtils.md5DigestAsHex(hashBytes);
    }

    private void traverseDirectory(String path, MessageDigest md) throws IOException {
        File file = new File(path);
        if (file.isDirectory()) {
            for (File subFile : Objects.requireNonNull(file.listFiles())) {
                traverseDirectory(subFile.getAbsolutePath(), md);
            }
        } else {
            try (InputStream is = new FileInputStream(file)) {
                byte[] buffer = new byte[1024];
                int numRead;
                while ((numRead = is.read(buffer)) != -1) {
                    md.update(buffer, 0, numRead);
                }
            }
        }
    }

    @Override
    public <T> boolean isRepositoryHashValid(T repository) {
        if (configurationService.getConfiguration().getBoolean(REPOSITORY_CHECKHASH_ENABLED, false)) {
            EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repository;
            try {
                String calculatedRepositoryHash = this.calculateRepositoryHash(repository);
                String configuredRepositoryHash = configurationService.getConfiguration().getString(String.format(REPOSITORY_HASH_PROPERTY_KEY_PATTERN, gitRepository.getCode()));
                return Objects.equals(calculatedRepositoryHash, configuredRepositoryHash);
            } catch (EasyCoreException exception) {
                LOG.error("Failed to calculate repository hash.", exception);
                return false;
            }
        } else {
            return true;
        }
    }

    /**
     * Sets easy git service.
     *
     * @param easyGitService the easy git service
     */
    public void setEasyGitService(EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }

    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}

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
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;

import jakarta.validation.ValidationException;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The implementation of {@link EasyRepositoryProvider} for a git repository
 */
public class EasyGitRepositoryProvider implements EasyRepositoryProvider<EasyGitRepositoryModel>, InitializingBean {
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

    private EasyCoreHelper easyCoreHelper;

    @Override
    public void getLatestFromRepository(final EasyGitRepositoryModel repository) throws EasyCoreException {
        LOG.debug("Getting latest for git repository '{}' remote.", repository.getCode());
        final EasyCoreConstants.GIT_STATUS result = easyGitService.pullRepo(repository);
        if (!EasyCoreConstants.GIT_STATUS.DONE.equals(result)) {
            throw new EasyCoreException(String.format("Cannot update easy repository '%s': %s", repository.getCode(),
                    describe(result, String.format("branch '%s'", repository.getBranch()))));
        }
        LOG.debug("Git Repository '{}' is successfully updated with latest version from remote.",
                repository.getCode());
    }

    /**
     * Says what is wrong, so that an administrator knows what to correct.
     *
     * @param status  the status of a Git operation that has failed
     * @param version the branch or the release that was asked for
     */
    static String describe(final EasyCoreConstants.GIT_STATUS status, final String version) {
        return switch (status) {
            case INVALID_URL -> "its URL can't be reached or is not a Git repository.";
            case BRANCH_NOT_FOUND -> String.format("%s does not exist in Git.", version);
            case AUTHENTICATION_REQUIRED, NOT_AUTHORIZED ->
                    "the Git server refused the access. Check the login and the secret of the repository.";
            default -> String.format("Git ended with the status %s.", status);
        };
    }

    @Override
    public void repositoryExists(final EasyGitRepositoryModel repository) throws EasyCoreException {
        LOG.debug("Validating git repository '{}'", repository.getCode());
        if (StringUtils.isBlank(repository.getBranch())) {
            throw new EasyCoreException("Git repository validation failed: branch cannot be empty.");
        }
        final EasyCoreConstants.GIT_STATUS result = easyGitService.validate(repository.getUrl(), repository.getBranch(), repository.getLogin(),
                repository.getSecret());
        if (!EasyCoreConstants.GIT_STATUS.DONE.equals(result)) {
            throw new EasyCoreException("Git repository validation failed.");
        }
        LOG.debug("Git Repository '{}' is a valid repository.", repository.getCode());
    }

    @Override
    public String getRepositoryVersion(final EasyGitRepositoryModel repository) {
        return easyGitService.getCommitId(repository.getLocation());
    }

    @Override
    public String calculateRepositoryHash(final EasyGitRepositoryModel repository) {
        if (easyCoreHelper.isEasyRepositoryCheckHashEnabled()) {
            return getHashForGitRepositoryModel(repository);
        } else {
            return null;
        }
    }

    private String getHashForGitRepositoryModel(final EasyGitRepositoryModel model) {

        final StringBuilder content = new StringBuilder();
        updateContent(content, model.getCode());
        updateContent(content, model.getName());
        updateContent(content, model.getUrl());
        updateContent(content, model.getBranch());
        updateContent(content, model.getLogin());
        updateContent(content, model.getSecret());
        updateContent(content, BooleanUtils.toStringTrueFalse(model.getValidated()));
        updateContent(content, String.valueOf(model.getCreationtime().getTime()));

        return easyCoreHelper.getHashForContent(content.toString());
    }

    private void updateContent(final StringBuilder content, final String value) {
        if (null != value) {
            content.append(value);
        }
    }

    @Override
    public void validateRepositoryHash(final EasyGitRepositoryModel repository) {
        if (easyCoreHelper.isEasyRepositoryCheckHashEnabled()) {
            final String key = String.format(REPOSITORY_HASH_PROPERTY_KEY_PATTERN, repository.getCode());
            if (CONFIGURED_REPOSITORY_HASHES.containsKey(key)) {
                final String calculatedRepositoryHash = this.calculateRepositoryHash(repository);
                final String configuredRepositoryHash = CONFIGURED_REPOSITORY_HASHES.get(key);
                if (configuredRepositoryHash == null) {
                    throw new ValidationException(String.format("Checksum hash property of the repository is missing. " +
                            "Update the property %s in SAP Commerce Cloud Portal.", key));
                }
                if (!Objects.equals(calculatedRepositoryHash, configuredRepositoryHash)) {
                    throw new ValidationException(String.format("Checksum hash property of the repository does not " +
                            "match the checksum hash attribute of the repository in Backoffice. Update the property " +
                            "%s in SAP Commerce Cloud Portal.", key));
                }
            }
        }
    }

    /**
     * Sets easy git service.
     *
     * @param easyGitService the easy git service
     */
    public void setEasyGitService(final EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    @Override
    public void afterPropertiesSet() {
        if (!CONFIGURED_REPOSITORY_HASHES.isEmpty()) {
            CONFIGURED_REPOSITORY_HASHES.clear();
        }
        final Iterator<String> keysIterator = configurationService.getConfiguration().getKeys(REPOSITORY_HASH_PROPERTY_KEY_PREFIX);
        while (keysIterator.hasNext()) {
            final String key = keysIterator.next();
            CONFIGURED_REPOSITORY_HASHES.put(key, configurationService.getConfiguration().getString(key));
        }
    }
}

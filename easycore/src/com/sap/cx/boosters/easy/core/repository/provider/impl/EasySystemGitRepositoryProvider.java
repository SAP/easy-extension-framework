/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.git.EasyGitService;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;

import jakarta.validation.ValidationException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The implementation of {@link EasyRepositoryProvider} for an {@link EasySystemGitRepositoryModel}. Since it extends
 * {@code EasyGitRepositoryModel}, it supports both authenticated and public git sources (login/secret are used when
 * present). When a {@code release} tag/ref is configured the checkout is pinned to that release; otherwise it falls
 * back to the inherited branch pull.
 */
public class EasySystemGitRepositoryProvider implements EasyRepositoryProvider<EasySystemGitRepositoryModel>, InitializingBean {

    private static final Logger LOG = LoggerFactory.getLogger(EasySystemGitRepositoryProvider.class);

    /**
     * The constant REPOSITORY_HASH_PROPERTY_KEY_PREFIX
     */
    public static final String REPOSITORY_HASH_PROPERTY_KEY_PREFIX = "easy.repository.checkhash.repo";

    /**
     * The constant REPOSITORY_HASH_PROPERTY_KEY_PATTERN
     */
    public static final String REPOSITORY_HASH_PROPERTY_KEY_PATTERN = "easy.repository.checkhash.repo.%s.hash";

    /**
     * The instance for configured repository hashes
     */
    private static final Map<String, String> CONFIGURED_REPOSITORY_HASHES = new ConcurrentHashMap<>();

    private EasyGitService easyGitService;

    private ConfigurationService configurationService;

    private EasyCoreHelper easyCoreHelper;

    @Override
    public void getLatestFromRepository(final EasySystemGitRepositoryModel repository) throws EasyCoreException {
        final EasyCoreConstants.GIT_STATUS result;
        if (StringUtils.isNotBlank(repository.getRelease())) {
            LOG.debug("Getting release '{}' for system repository '{}'.", repository.getRelease(), repository.getCode());
            result = easyGitService.pullRelease(repository.getUrl(), repository.getRelease(), repository.getLocation(),
                    repository.getLogin(), repository.getSecret());
        } else {
            LOG.debug("Getting latest of branch '{}' for system repository '{}'.", repository.getBranch(), repository.getCode());
            result = easyGitService.pullRepo(repository);
        }
        if (!EasyCoreConstants.GIT_STATUS.DONE.equals(result)) {
            final String version = StringUtils.isNotBlank(repository.getRelease())
                    ? String.format("release '%s'", repository.getRelease()) : String.format("branch '%s'", repository.getBranch());
            throw new EasyCoreException(String.format("Cannot update system repository '%s': %s", repository.getCode(),
                    EasyGitRepositoryProvider.describe(result, version)));
        }
        LOG.debug("System repository '{}' successfully updated.", repository.getCode());
    }

    @Override
    public void repositoryExists(final EasySystemGitRepositoryModel repository) throws EasyCoreException {
        LOG.debug("Validating system repository '{}'", repository.getCode());
        if (StringUtils.isNotBlank(repository.getRelease())) {
            final List<String> tags = easyGitService.listRemoteTags(repository.getUrl(), repository.getLogin(),
                    repository.getSecret());
            if (CollectionUtils.isEmpty(tags)) {
                throw new EasyCoreException("System repository validation failed: no releases found or invalid URL.");
            }
            if (!tags.contains(repository.getRelease())) {
                throw new EasyCoreException(String.format(
                        "System repository validation failed: release '%s' not found in remote repository.",
                        repository.getRelease()));
            }
        } else {
            final EasyCoreConstants.GIT_STATUS result = easyGitService.validate(repository.getUrl(),
                    repository.getBranch(), repository.getLogin(), repository.getSecret());
            if (!EasyCoreConstants.GIT_STATUS.DONE.equals(result)) {
                throw new EasyCoreException("System repository validation failed.");
            }
        }
        LOG.debug("System repository '{}' is a valid repository.", repository.getCode());
    }

    @Override
    public String getRepositoryVersion(final EasySystemGitRepositoryModel repository) {
        return easyGitService.getCommitId(repository.getLocation());
    }

    @Override
    public List<String> getAvailableReleases(final EasySystemGitRepositoryModel repository) throws EasyCoreException {
        return easyGitService.listRemoteTags(repository.getUrl(), repository.getLogin(), repository.getSecret());
    }

    @Override
    public String calculateRepositoryHash(final EasySystemGitRepositoryModel repository) {
        if (easyCoreHelper.isEasyRepositoryCheckHashEnabled()) {
            return getHashForSystemRepositoryModel(repository);
        } else {
            return null;
        }
    }

    private String getHashForSystemRepositoryModel(final EasySystemGitRepositoryModel model) {
        final StringBuilder content = new StringBuilder();
        updateContent(content, model.getCode());
        updateContent(content, model.getName());
        updateContent(content, model.getUrl());
        updateContent(content, model.getBranch());
        updateContent(content, model.getLogin());
        updateContent(content, model.getSecret());
        updateContent(content, model.getRelease());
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
    public void validateRepositoryHash(final EasySystemGitRepositoryModel repository) {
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

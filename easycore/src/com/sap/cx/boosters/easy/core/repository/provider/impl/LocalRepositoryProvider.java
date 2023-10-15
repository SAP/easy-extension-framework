/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.nio.file.Path;

/**
 * The implementation of {@link EasyRepositoryProvider} for a local repository
 */
public class LocalRepositoryProvider implements EasyRepositoryProvider {
    /**
     * The logger constant for {@link LocalRepositoryProvider}
     */
    private static final Logger LOG = LoggerFactory.getLogger(LocalRepositoryProvider.class);

    /**
     * The instance of {@link EasyConfigurationHelper}
     */
    private EasyConfigurationHelper easyConfigurationHelper;

    @Override
    public <T> void getLatestFromRepository(T repository) throws EasyCoreException {
        EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repository;
        LOG.debug("Getting latest for local repository '{}' remote.", localRepository.getCode());
        var sourceDirectory = Path.of(localRepository.getSourceLocation());
        try {
            FileFilter fileFilter = file -> !file.isHidden();
            File targetDirectory = Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), localRepository.getLocation()).toFile();
            FileUtils.deleteQuietly(targetDirectory);
            LOG.info("Copying repository from source location...");
            FileUtils.copyDirectory(sourceDirectory.toFile(), targetDirectory, fileFilter, false);
            LOG.info("Copied repository from source location.");
        } catch (IOException e) {
            throw new EasyCoreException("Unable to copy repository from source location.", e);
        }
        LOG.debug("Local Repository '{}' is successfully updated with latest version from source location.",
                localRepository.getCode());
    }

    @Override
    public <T> void repositoryExists(T repository) throws EasyCoreException {
        EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repository;
        LOG.debug("Validating local repository '{}'", localRepository.getCode());
        var sourceDirectory = Path.of(localRepository.getSourceLocation());
        if (!sourceDirectory.toFile().exists()) {
            throw new EasyCoreException("Local repository validation failed. No repository found at given path.");
        }
        LOG.debug("local Repository '{}' is a valid repository.", localRepository.getCode());
    }

    @Override
    public String getRepositoryVersion(String location) {
        return String.valueOf(Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), location).toFile().lastModified());
    }

    @Override
    public <T> String calculateRepositoryHash(T repository) {
        return StringUtils.EMPTY;
    }

    @Override
    public <T> boolean isRepositoryHashValid(T repository) {
        return true;
    }

    /**
     * Sets easy core helper.
     *
     * @param easyConfigurationHelper the easy core helper
     */
    public void setEasyConfigurationHelper(EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }
}

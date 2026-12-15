/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * The implementation of {@link EasyRepositoryProvider} for a local repository
 */
public class LocalRepositoryProvider implements EasyRepositoryProvider<EasyLocalRepositoryModel> {
    /**
     * The logger constant for {@link LocalRepositoryProvider}
     */
    private static final Logger LOG = LoggerFactory.getLogger(LocalRepositoryProvider.class);

    @Override
    public void getLatestFromRepository(final EasyLocalRepositoryModel repository) {
        LOG.debug("Local Repository refers to the source location, no update required.");
    }

    @Override
    public void repositoryExists(final EasyLocalRepositoryModel repository) throws EasyCoreException {
        LOG.debug("Validating local repository '{}'", repository.getCode());
        final Path sourceDirectory = Path.of(repository.getSourceLocation());
        if (!sourceDirectory.toFile().exists()) {
            throw new EasyCoreException("Local repository validation failed. No repository found at given path.");
        }
        LOG.debug("local Repository '{}' is a valid repository.", repository.getCode());
    }

    @Override
    public String getRepositoryVersion(final EasyLocalRepositoryModel repository) {
        return String.valueOf(Path.of(repository.getSourceLocation()).toFile().lastModified());
    }

    @Override
    public String calculateRepositoryHash(final EasyLocalRepositoryModel repository) {
        return StringUtils.EMPTY;
    }

    @Override
    public void validateRepositoryHash(final EasyLocalRepositoryModel repository) {
        LOG.debug("Repository has validation is not applicable for local repository.");
    }


}

/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

/**
 * The interface Easy repository provider.
 */
public interface EasyRepositoryProvider {
    /**
     * Gets latest from repository.
     *
     * @param <T>        the type parameter
     * @param repository the repository
     *
     * @throws EasyCoreException the easy core exception
     */
    <T> void getLatestFromRepository(T repository) throws EasyCoreException;

    /**
     * Validate repository.
     *
     * @param <T>        the type parameter
     * @param repository the repository
     *
     * @throws EasyCoreException the easy core exception
     */
    <T> void validateRepository(T repository) throws EasyCoreException;

    /**
     * Gets repository version.
     *
     * @param <T>      the type parameter
     * @param location the location
     *
     * @return the repository version
     */
    String getRepositoryVersion(String location);

    /**
     * Gets repository hash.
     *
     * @param <T>        the type parameter
     * @param repository the repository
     *
     * @return the repository hash
     * @throws EasyCoreException the easy core exception
     */
    <T> String calculateRepositoryHash(T repository) throws EasyCoreException;

    /**
     * Validates repository hash.
     *
     * @param <T>        the type parameter
     * @param repository the repository
     *
     * @return true if repository hash is valid
     */
    <T> boolean isRepositoryHashValid(T repository);
}

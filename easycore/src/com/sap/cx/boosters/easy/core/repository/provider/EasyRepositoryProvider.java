/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import java.util.Collections;
import java.util.List;

/**
 * The interface Easy repository provider.
 */
public interface EasyRepositoryProvider<T extends EasyRepositoryModel> {
    /**
     * Gets latest from repository.
     *
     * @param repository the repository
     * @throws EasyCoreException the easy core exception
     */
    void getLatestFromRepository(T repository) throws EasyCoreException;

    /**
     * Check if repository checked out.
     *
     * @param repository the repository
     *
     * @throws EasyCoreException if repository doesn't exist
     */
    void repositoryExists(T repository) throws EasyCoreException;

    /**
     * Gets repository version.
     *
     * @param repository the repository
     * @return the repository version
     */
    String getRepositoryVersion(T repository);

    /**
     * Gets repository hash.
     *
     * @param repository the repository
     * @return the repository hash
     */
    String calculateRepositoryHash(T repository);

    /**
     * Validates repository hash.
     *
     * @param repository the repository
     */
    void validateRepositoryHash(T repository);

    /**
     * Gets the available release versions (git tags) that this repository can be updated/upgraded to. Providers that
     * do not support release selection return an empty list.
     *
     * @param repository the repository
     * @return the available release tags (empty by default)
     * @throws EasyCoreException the easy core exception
     */
    default List<String> getAvailableReleases(T repository) throws EasyCoreException {
        return Collections.emptyList();
    }
}

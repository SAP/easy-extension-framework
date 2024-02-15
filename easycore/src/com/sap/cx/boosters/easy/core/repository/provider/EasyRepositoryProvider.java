/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.provider;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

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
     * @throws EasyCoreException the easy core exception
     */
    String calculateRepositoryHash(T repository) throws EasyCoreException;

    /**
     * Validates repository hash.
     *
     * @param repository the repository
     * @return true if repository hash is valid
     */
    boolean isRepositoryHashValid(T repository);
}

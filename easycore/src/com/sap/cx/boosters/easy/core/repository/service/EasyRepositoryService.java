/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.service;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;

import java.util.List;

/**
 * This class provides service APIs to:
 * <ul>
 *     <li>update the repository from its remote location</li>
 *     <li>get the repository provider for the repository type</li>
 *     <li>get the version of repository</li>
 *     <li>get the list of extensions from repository</li>
 *     <li>get the repository for repository code</li>
 * </ul>
 */
public interface EasyRepositoryService {

    /**
     * Updates the repository with details of extensions and location
     *
     * @param repository the repository
     * @param eventId the eventId
     * @param updateInDB the flag to control update in database
     * @throws EasyCoreException the easy core exception
     */
    void updateRepository(EasyRepositoryModel repository, String eventId, boolean updateInDB) throws EasyCoreException;

    /**
     * wrapping boilerplate check for repo code in method.
     *
     * @param code the code
     * @return the repository by code
     */
    EasyRepositoryModel getRepositoryByCode(String code);

    /**
     * Gets repository provider.
     *
     * @param type the type
     * @return the repository provider
     */
    EasyRepositoryProvider getRepositoryProvider(String type);

    /**
     * Gets repository version.
     *
     * @param repository the repository
     * @return the repository version
     */
    String getRepositoryVersion(EasyRepositoryModel repository);

    /**
     * Gets repositories.
     *
     * @return the repositories
     */
    List<EasyRepository> getRepositories();

    /**
     * Gets repository for code.
     *
     * @param code the code
     * @return the repository for code
     */
    EasyRepository getRepositoryForCode(String code);

    /**
     * Validates the repository Hash.
     *
     * @param repository the repository
     * @throws EasyCoreException if the repository hash is not valid
     */
    void validateRepositoryHash(EasyRepositoryModel repository) throws EasyCoreException;
}

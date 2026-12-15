/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.service;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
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
     * @param event      the local event
     * @param updateInDB the flag to control update in database
     * @throws EasyCoreException the easy core exception
     */
    void updateRepository(EasyRepositoryModel repository, EasyLocalEventModel event, boolean updateInDB) throws EasyCoreException;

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
    EasyRepositoryProvider<EasyRepositoryModel> getRepositoryProvider(String type);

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
     * Gets the available release versions (git tags) that a repository can be updated/upgraded to. Only meaningful for
     * an {@code EasySystemGitRepository}; other repository types return an empty list.
     *
     * @param code the repository code
     * @return the available release tags, newest-name first (empty if not applicable)
     * @throws EasyCoreException the easy core exception
     */
    List<String> getAvailableReleases(String code) throws EasyCoreException;

}

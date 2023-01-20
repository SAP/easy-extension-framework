/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.service;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

import java.util.List;

/**
 * The interface Easy repository service.
 */
public interface EasyRepositoryService {

    /**
     * Updates the repository with details of extensions and location
     *
     * @param code the code
     *
     * @throws EasyCoreException the easy core exception
     */
    void updateRepository(String code) throws EasyCoreException;


    /**
     * Gets repository provider.
     *
     * @param type the type
     *
     * @return the repository provider
     */
    EasyRepositoryProvider getRepositoryProvider(String type);

    /**
     * Gets repository version.
     *
     * @param repository the repository
     *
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
     *
     * @return the repository for code
     */
    EasyRepository getRepositoryForCode(String code);

    /**
     * Install extensions.
     *
     * @param repository    the repository
     * @param parameters    the parameters
     * @param onlyInstalled the only installed
     *
     * @throws EasyCoreException the easy core exception
     */
    void installExtensions(EasyRepositoryModel repository,
                           EasyExtensionActionParameters parameters, boolean onlyInstalled) throws EasyCoreException;
}

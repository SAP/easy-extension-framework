/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;

import java.util.List;


/**
 * The interface Easy extension service.
 */
public interface EasyExtensionService {

    /**
     * Loads the easy extensions from configured git repository at server startup
     *
     * @return the status of the easy extension loading process execution
     */
    boolean loadEasyExtensionsAtStartup();

    /**
     * Reload easy extensions: pull the extensions from the repository, initialize the properties, load beans,
     * initialize easy ImpEx file and execute Init Groovy script
     *
     * @param repoCode           the code for the git repository item
     * @param globalDeploymentId the global deployment unique identifier for easy deployments
     * @param userId             the user who triggered the deployment
     *
     * @throws EasyCoreException for any error while reloading the easy extensions
     */
    void reloadEasyExtensions(String repoCode, String globalDeploymentId, String userId) throws EasyCoreException;

    /**
     * Reload easy extensions: pull the extensions from the repository, initialize the properties, load beans,
     * initialize easy ImpEx file and execute Init Groovy script
     *
     * @param pullRepo           the pull repo
     * @param repoCode           the code for the git repository item
     * @param globalDeploymentId the global deployment unique identifier for easy deployments
     * @param userId             the user who triggered the deployment
     *
     * @throws EasyCoreException for any error while reloading the easy extensions
     */
    void reloadEasyExtensions(boolean pullRepo, String repoCode, String globalDeploymentId, String userId) throws EasyCoreException;

    /**
     * Reloads the selective features of the easy extensions from the configured git repository
     *
     * @param reloadParameters the reload parameters to guide what to be reloaded
     * @param repoCode         the code for the git repository item
     *
     * @throws EasyCoreException for any error while reloading the easy extensions
     */
    void reloadEasyExtensions(final EasyExtensionReloadParameters reloadParameters,
                              final String repoCode) throws EasyCoreException;

    /**
     * Retrieves the list of configured repositories
     *
     * @return the list of configured repositories {@link EasyRepository}
     */
    List<EasyRepository> getRepositories();

    /**
     * Updates the repository with details of extensions and location
     *
     * @param code the code
     *
     * @throws EasyCoreException the easy core exception
     */
    void updateRepository(String code) throws EasyCoreException;

}

/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.util.List;

/**
 * Loads and reloads the easy extensions from the git repositories.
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
     * @param secret             the secret for the git repository
     * @param globalDeploymentId the global deployment unique identifier for easy deployments
     *
     * @throws EasyCoreException for any error while reloading the easy extensions
     */
    void reloadEasyExtensions(String secret, String globalDeploymentId) throws EasyCoreException;

    /**
     * Reloads the selective features of the easy extensions from the configured git repository
     *
     * @param pullRepo           indicates if a git pull must execute to take the latest code from git repository
     * @param initProperties     indicates if the properties from the git source must initialize in this execution
     * @param loadBeans          indicates if the spring beans must reload with reload of extensions
     * @param initImpex          indicates if the impex script must import with reload of extensions
     * @param initScript         indicates if the groovy scripts must execute with reload of extensions
     * @param secret             the secret for the gt repository
     * @param globalDeploymentId the global deployment unique identifier for easy deployments
     *
     * @throws EasyCoreException for any error while reloading the easy extensions
     */
    void reloadEasyExtensions(boolean pullRepo, boolean initProperties, boolean loadBeans, boolean initImpex, boolean initScript,
                              String secret, String globalDeploymentId) throws EasyCoreException;

    /**
     * Retrieves the list of easy extensions
     *
     * @return the list of easy extensions
     */
    List<EasyExtension> getEasyExtensions();

}

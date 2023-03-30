/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

/**
 * The installer to provide the following capabilities:
 * <ul>
 *     li>Update repository from remote location</li>
 *     <li>install/re-install an extension</li>
 *     <li>uninstall an extension</li>
 * </ul>
 */
public interface EasyInstaller {

    /**
     * updates the repository to latest from remote location
     * @param code the repository code
     * @throws EasyCoreException if repository update fails
     */
    void updateRepository(String code) throws EasyCoreException;


    /**
     * updates the repository to latest from remote location on current node
     * @param code the repository code
     * @throws EasyCoreException if repository update fails
     */
    void updateRepositoryOnCurrentNode(String code) throws EasyCoreException;

    /**
     * Installs an easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     *
     * @throws EasyCoreException the easy core exception
     */
    void install(String repositoryCode, String extensionId) throws EasyCoreException;

    /**
     * Installs an easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     *
     * @throws EasyCoreException the easy core exception
     */
    void reinstall(String repositoryCode, String extensionId) throws EasyCoreException;

    /**
     * Installs an easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @param parameters     the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void install(String repositoryCode, String extensionId,
                 final EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Installs an easy extension.
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void install(EasyExtension easyExtension, final EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Re-installs already installed extensions on server startup
     *
     */
    void reinstallOnStartup();


    void reinstallOnStartup(EasyExtensionActionParameters parameters);

    /**
     * Uninstall easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @param parameters     the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstall(String repositoryCode, String extensionId, final EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstall(EasyExtension easyExtension, final EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param repositoryCode the easy extension
     * @param extensionId    the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstall(String repositoryCode, String extensionId) throws EasyCoreException;
}

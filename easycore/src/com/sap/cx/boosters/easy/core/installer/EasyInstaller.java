/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.util.Map;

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
     *
     * @param code the repository code
     * @return the easy event id
     */
    String updateRepository(String code) throws EasyCoreException;

    /**
     * updates the repository to latest from remote location
     *
     * @param code  the repository code
     * @param async execute asynchronously
     * @return the easy event id
     */
    String updateRepository(String code, boolean async) throws EasyCoreException;

    /**
     * Sets the target release on a system repository ({@code EasySystemGitRepository}) and then updates it to that
     * release. Used by the UI release-version selection. For a non-system repository, or a blank release, this behaves
     * like {@link #updateRepository(String, boolean)}.
     *
     * @param code    the repository code
     * @param release the release tag/ref to update/upgrade to (may be blank)
     * @param async   execute asynchronously
     * @return the easy event id
     * @throws EasyCoreException the easy core exception
     */
    String updateRepository(String code, String release, boolean async) throws EasyCoreException;

    String install(String repositoryCode, String extensionId) throws EasyCoreException;

    /**
     * Installs an easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @param configuration    the configuration for installation
     * @return the event id
     * @throws EasyCoreException the easy core exception
     */
    String install(String repositoryCode, String extensionId, Map<String, Object> configuration) throws EasyCoreException;

    /**
     * Installs an easy extension. In a cluster, a synchronous installation is only possible on a node of the master node group.
     * On another node it is done asynchronously, except during an initialization.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @param configuration    the configuration for installation
     * @param async          execute asynchronously
     * @return the event id, the installation can still be running
     * @throws EasyCoreException the easy core exception
     */
    String install(String repositoryCode, String extensionId, Map<String, Object> configuration, boolean async) throws EasyCoreException;

    /**
     * Installs an easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @return the event id
     * @throws EasyCoreException the easy core exception
     */
    String reinstall(String repositoryCode, String extensionId) throws EasyCoreException;

    /**
     * Installs an easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @param async          execute asynchronously
     * @return the event id
     * @throws EasyCoreException the easy core exception
     */
    String reinstall(String repositoryCode, String extensionId, boolean async) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param repositoryCode the easy extension
     * @param extensionId    the action parameters
     * @return the event id
     * @throws EasyCoreException the easy core exception
     */
    String uninstall(String repositoryCode, String extensionId) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param repositoryCode the easy extension
     * @param extensionId    the action parameters
     * @param async          execute asynchronously
     * @return the event id
     * @throws EasyCoreException the easy core exception
     */
    String uninstall(String repositoryCode, String extensionId, boolean async) throws EasyCoreException;

}

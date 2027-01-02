/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.util.Map;
import java.util.Set;

/**
 * The installer to provide the following capabilities:
 * <ul>
 *     li>Update repository from remote location</li>
 *     <li>install/re-install an extension</li>
 *     <li>uninstall an extension</li>
 *     <li>install, re-install or uninstall all extensions of a repository</li>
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
     * @throws EasyCoreException if the repository is updated synchronously and the update has failed on this node, with the reason and the event id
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

    /**
     * Installs all extensions of a repository that are not installed or have a newer revision, each one after the extensions that
     * it requires. This must be allowed for the repository, see {@code EasyRepository.bulkOperationsEnabled}. In a cluster, it
     * always runs on a node of the master node group, so it is only synchronous on such a node.
     *
     * @param repositoryCode the repository code
     * @param configurations the installation configurations by extension id, can be empty. An extension without one here uses the stored one
     * @param async          execute asynchronously
     * @return the event id, the installation can still be running
     * @throws EasyCoreException if this is not possible. Then nothing is installed
     */
    default String installRepository(final String repositoryCode, final Map<String, Map<String, Object>> configurations, final boolean async) throws EasyCoreException {
        return this.installRepository(repositoryCode, configurations, Set.of(), async);
    }

    /**
     * Installs the extensions of a repository like {@link #installRepository(String, Map, boolean)}, but without some of them. An
     * extension that is left out stays as it is, also if it is installed and has a newer revision.
     *
     * @param repositoryCode     the repository code
     * @param configurations     the installation configurations by extension id, can be empty
     * @param excludedExtensions the ids of the extensions that are left out
     * @param async              execute asynchronously
     * @return the event id, the installation can still be running
     * @throws EasyCoreException if this is not possible, for example because another extension requires one that is left out. Then nothing is installed
     */
    String installRepository(String repositoryCode, Map<String, Map<String, Object>> configurations, Set<String> excludedExtensions, boolean async) throws EasyCoreException;

    /**
     * Checks what an extension requires and its files, as its installation does. So the caller of an asynchronous installation can know
     * before its start that it would be refused. This changes nothing. The configuration is not checked.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @throws jakarta.validation.ValidationException if the extension can't be installed, the message names all reasons
     */
    void checkInstallation(String repositoryCode, String extensionId);

    /**
     * Checks if an extension can be uninstalled, as its uninstallation does. So the caller of an asynchronous uninstallation can know
     * before its start that it would be refused. This changes nothing.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @throws jakarta.validation.ValidationException if the extension is locked, or if installed extensions require it. The message names them
     */
    void checkUninstallation(String repositoryCode, String extensionId);

    /**
     * Reloads all installed extensions of a repository, each one after the extensions that it requires.
     *
     * @param repositoryCode the repository code
     * @param async          execute asynchronously
     * @return the event id
     * @throws EasyCoreException if this is not possible. Then nothing is reloaded
     * @see #installRepository(String, Map, boolean)
     */
    String reinstallRepository(String repositoryCode, boolean async) throws EasyCoreException;

    /**
     * Uninstalls all installed extensions of a repository, each one before the extensions that it requires.
     *
     * @param repositoryCode the repository code
     * @param async          execute asynchronously
     * @return the event id
     * @throws EasyCoreException if this is not possible. Then nothing is uninstalled
     * @see #installRepository(String, Map, boolean)
     */
    String uninstallRepository(String repositoryCode, boolean async) throws EasyCoreException;

}

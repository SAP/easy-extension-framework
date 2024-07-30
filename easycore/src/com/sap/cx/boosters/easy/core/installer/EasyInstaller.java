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
     * Installs an easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @param configuration    the configuration for installation
     * @param async          execute asynchronously
     * @return the event id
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

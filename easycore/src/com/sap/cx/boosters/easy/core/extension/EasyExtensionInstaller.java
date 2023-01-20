/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

/**
 * The installer to provide the following capabilities:
 * <ul>
 *     <li>install an extension</li>
 *     <li>uninstall an extension</li>
 * </ul>
 */
public interface EasyExtensionInstaller {

    /**
     * Load easy extension.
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
     * Load easy extension.
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void install(EasyExtension easyExtension, final EasyExtensionActionParameters parameters) throws EasyCoreException;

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
}

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

/**
 * The interface Easy extension installer.
 */
public interface EasyExtensionInstaller {

    /**
     * Load easy extension.
     *
     * @param repositoryCode   the repository code
     * @param extensionId      the extension id
     * @param parameters the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void loadEasyExtension(String repositoryCode, String extensionId,
                           final EasyExtensionActionParameters parameters) throws EasyCoreException;


    /**
     * Load easy extension.
     *
     * @param easyExtension    the easy extension
     * @param parameters the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void loadEasyExtension(EasyExtension easyExtension, final EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     * @param parameters the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstallEasyExtension(String repositoryCode, String extensionId, final EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param easyExtension the easy extension
     * @param parameters the action parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstallEasyExtension(EasyExtension easyExtension, final EasyExtensionActionParameters parameters) throws EasyCoreException;
}

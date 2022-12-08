/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;

/**
 * The interface Easy extension installer.
 */
public interface EasyExtensionInstaller {

    /**
     * Load easy extension.
     *
     * @param repositoryCode   the repository code
     * @param extensionId      the extension id
     * @param reloadParameters the reload parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void loadEasyExtension(String repositoryCode, String extensionId,
                           final EasyExtensionReloadParameters reloadParameters) throws EasyCoreException;


    /**
     * Load easy extension.
     *
     * @param easyExtension    the easy extension
     * @param reloadParameters the reload parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void loadEasyExtension(EasyExtension easyExtension, final EasyExtensionReloadParameters reloadParameters) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstallEasyExtension(String repositoryCode, String extensionId) throws EasyCoreException;

    /**
     * Uninstall easy extension.
     *
     * @param easyExtension the easy extension
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstallEasyExtension(EasyExtension easyExtension) throws EasyCoreException;
}

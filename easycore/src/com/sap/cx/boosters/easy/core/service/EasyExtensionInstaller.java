/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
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
     */
    void loadEasyExtension(String repositoryCode, String extensionId,
                           final EasyExtensionReloadParameters reloadParameters);


    /**
     * Load easy extension.
     *
     * @param easyExtension    the easy extension
     * @param reloadParameters the reload parameters
     */
    void loadEasyExtension(EasyExtension easyExtension, final EasyExtensionReloadParameters reloadParameters);

    /**
     * Uninstall easy extension.
     *
     * @param repositoryCode the repository code
     * @param extensionId    the extension id
     */
    void uninstallEasyExtension(String repositoryCode, String extensionId);

    /**
     * Uninstall easy extension.
     *
     * @param easyExtension the easy extension
     */
    void uninstallEasyExtension(EasyExtension easyExtension);
}

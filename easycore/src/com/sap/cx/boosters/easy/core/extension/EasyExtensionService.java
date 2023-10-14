/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.List;


/**
 * The service to provide the following capabilities:
 * <ul>
 *     <li>install a list of extensions</li>
 *     <li>install an extension</li>
 *     <li>uninstall an extension</li>
 *     <li>retrieve an extension for the repository code and extension id</li>
 * </ul>
 */
public interface EasyExtensionService {

    /**
     * Gets extension by repository code and extension id.
     *
     * @param repository  the repository code
     * @param extensionId the extension id
     * @return the extension by repository code and extension id
     */
    EasyExtension getExtensionByRepositoryCodeAndExtensionId(String repository, String extensionId);

    EasyExtensionModel getExtensionForRepositoryCodeAndExtensionId(String repoCode, String extensionId);

    /**
     * Retrieves the list of already installed extensions across repositories
     *
     * @return list of already installed extensions
     */
    List<EasyExtensionModel> getInstalledExtensions();
}
/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.List;
import java.util.Map;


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

    /**
     * Retrieves the installed extensions that require an extension, directly or through other extensions
     *
     * @param extension the required extension
     * @return the dependent extensions, each one after the extensions that it requires
     */
    List<EasyExtensionModel> getInstalledDependents(EasyExtensionModel extension);

    /**
     * Sorts extensions, so that each one comes after the extensions that it requires. Extensions that do not require each other
     * keep their order.
     *
     * @param extensions the extensions to sort
     * @return the sorted extensions
     */
    List<EasyExtensionModel> sortByEasyDependencies(List<EasyExtensionModel> extensions);

    /**
     * Save the extension configuration
     *
     * @param extension     the extension model
     * @param configuration the configuration of the extension
     */
    void saveExtensionConfiguration(EasyExtensionModel extension, Map<String, Object> configuration) throws EasyCoreException;

}
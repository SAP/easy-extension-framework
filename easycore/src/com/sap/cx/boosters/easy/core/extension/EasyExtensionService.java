/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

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
     * Installs an extensions.
     *
     * @param extensions the extensions
     * @param parameters the action parameters
     */
    void installExtensions(List<EasyExtension> extensions, EasyExtensionActionParameters parameters);

    void validateUnInstallation(String repoCode, String id) throws EasyCoreException;

    /**
     * Installs an extension.
     *
     * @param repoCode    the repository code
     * @param extensionId the extension id
     * @param parameters  the action parameters
     * @throws EasyCoreException if installation fails
     */
    void installExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Installa an extension.
     *
     * @param extension  the extension
     * @param parameters the action parameters
     * @throws EasyCoreException if installation fails
     */
    void installExtension(EasyExtension extension, EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Uninstalls an extension.
     *
     * @param repoCode    the repository code
     * @param extensionId the extension id
     * @param parameters  the action parameters
     * @throws EasyCoreException if uninstallation fails
     */
    void uninstallExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters) throws EasyCoreException;

    /**
     * Uninstalls an extension.
     *
     * @param extension  the extension
     * @param parameters the action parameters
     * @throws EasyCoreException if uninstallation fails
     */
    void uninstallExtension(EasyExtension extension, EasyExtensionActionParameters parameters) throws EasyCoreException;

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
    List<EasyExtension> getInstalledExtensions();

    /**
     * Validates the extension installation
     * @param extension the easy extension
     * @param validatePrerequisites if the prerequisites should be validated
     * @param validateRepoVersion if the repository version should be validated
     * @param validateInstalledVersion if the repository version should be validated
     * @throws EasyCoreException if validation fails
     */
    void validateInstallation(EasyExtension extension, boolean validatePrerequisites, boolean validateRepoVersion, boolean validateInstalledVersion) throws EasyCoreException;

    void validateUnInstallation(EasyExtension extension) throws EasyCoreException;

    /**
     * Validates the extension installation
     * @param repoCode the code of the repository to which easy extension belongs
     * @param id the easy extension id
     * @param validatePrerequisites if the prerequisites should be validated
     * @param validateRepoVersion if the repository version should be validated
     * @param validateInstalledVersion if the repository version should be validated
     * @throws EasyCoreException if validation fails
     */
    void validateInstallation(String repoCode, String id, boolean validatePrerequisites, boolean validateRepoVersion, boolean validateInstalledVersion) throws EasyCoreException;
}
/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

import java.util.List;


/**
 * The interface Easy extension service.
 */
public interface EasyExtensionService {

    /**
     * Install extensions.
     *
     * @param extensions the extensions
     * @param parameters the parameters
     */
    void installExtensions(List<EasyExtension> extensions, EasyExtensionActionParameters parameters);

    /**
     * Install extension.
     *
     * @param repoCode    the repo code
     * @param extensionId the extension id
     * @param parameters  the parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void installExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    /**
     * Install extension.
     *
     * @param extension  the extension
     * @param parameters the parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void installExtension(EasyExtension extension, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    /**
     * Uninstall extension.
     *
     * @param repoCode    the repo code
     * @param extensionId the extension id
     * @param parameters  the parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstallExtension(String repoCode, String extensionId, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    /**
     * Uninstall extension.
     *
     * @param extension  the extension
     * @param parameters the parameters
     *
     * @throws EasyCoreException the easy core exception
     */
    void uninstallExtension(EasyExtension extension, EasyExtensionActionParameters parameters)  throws EasyCoreException;

    /**
     * Gets extension by repository code and extension id.
     *
     * @param repository  the repository
     * @param extensionId the extension id
     *
     * @return the extension by repository code and extension id
     *
     * @throws EasyCoreException the easy core exception
     */
    EasyExtension getExtensionByRepositoryCodeAndExtensionId(String repository, String extensionId) throws EasyCoreException;

}

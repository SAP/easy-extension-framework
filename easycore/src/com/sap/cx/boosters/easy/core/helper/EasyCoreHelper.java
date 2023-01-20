/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import javax.validation.constraints.NotBlank;
import java.io.File;
import java.util.List;

/**
 * The interface Easy core helper.
 */
public interface EasyCoreHelper {
    /**
     * Format version string.
     *
     * @param repositoryVersion the repository version
     * @param extensionVersion  the extension version
     *
     * @return the string
     */
    String formatVersion(final String repositoryVersion, final String extensionVersion);

    /**
     * Gets installation directory.
     *
     * @param easyExtension the easy extension
     *
     * @return the installation directory
     */
    String getInstallationDirectory(EasyExtension easyExtension);

    /**
     * Gets available version directory.
     *
     * @param easyExtension the easy extension
     *
     * @return the available version directory
     */
    String getAvailableVersionDirectory(EasyExtension easyExtension);

    /**
     * Gets repository directory.
     *
     * @param easyExtension the easy extension
     *
     * @return the repository directory
     */
    String getRepositoryDirectory(EasyExtension easyExtension);

    /**
     * Gets repository base directory.
     *
     * @return the repository base directory
     */
    String getRepositoryBaseDirectory();

    /**
     * Is easy extension boolean.
     *
     * @param easyExtensionDir the easy extension dir
     *
     * @return the boolean
     */
    boolean isEasyExtension(File easyExtensionDir);

    /**
     * Parse easy extensions list.
     *
     * @param repository the repository
     *
     * @return the list
     *
     * @throws EasyCoreException the easy core exception
     */
    List<EasyExtension> parseEasyExtensions(EasyRepositoryModel repository) throws EasyCoreException;

    /**
     * Parse easy extension easy extension.
     *
     * @param easyExtensionDir the easy extension dir
     *
     * @return the easy extension
     */
    EasyExtension parseEasyExtension(File easyExtensionDir);

    boolean easyEnabled();

    /**
     * Sanitize string.
     *
     * @param input the input
     *
     * @return the string
     */
    String sanitize(@NotBlank String input);
}

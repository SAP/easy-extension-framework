/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import javax.validation.constraints.NotBlank;
import java.io.File;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/**
 * The interface Easy core helper.
 */
public interface EasyCoreHelper {
    /**
     * Format version string from repository version and extension version.
     *
     * @param repositoryVersion the repository version
     * @param extensionVersion  the extension version
     * @return the string
     */
    String formatVersion(final String repositoryVersion, final String extensionVersion);

    /**
     * Gets installation directory.
     *
     * @param easyExtension the easy extension
     * @return the installation directory
     */
    String getInstallationDirectory(EasyExtension easyExtension);

    /**
     * Gets available version directory.
     *
     * @param easyExtension the easy extension
     * @return the available version directory
     */
    String getAvailableVersionDirectory(EasyExtension easyExtension);

    /**
     * Gets repository directory.
     *
     * @param easyExtension the easy extension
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
     * indicates if a file system directory is an easy extension
     *
     * @param easyExtensionDir the easy extension directory on file system
     * @return true if file system directory is an easy extension
     */
    boolean isEasyExtension(File easyExtensionDir);

    /**
     * Retrieves easy extensions list from the repository.
     *
     * @param repository the repository
     * @return the list of easy extensions
     * @throws EasyCoreException for any error that occurs while retrieving the easy extensions for the repository
     */
    List<EasyExtension> parseEasyExtensions(EasyRepositoryModel repository) throws EasyCoreException;

    /**
     * Parse easy extension from an easy extension file system directory.
     *
     * @param easyExtensionDir the easy extension directory on the file system
     * @return the easy extension
     */
    EasyExtension parseEasyExtension(File easyExtensionDir);

    /**
     * Checks if the easy extension available at a directory is supported on current deployed easy version
     *
     * @param extension the easy extension
     * @return true if supported, false otherwise
     */
    boolean isExtensionSupportedWithDeployedEasyVersion(EasyExtension extension);

    /**
     * provides the flat to indicate if easy is enabled
     *
     * @return true if easy is enabled
     */
    boolean easyEnabled();

    /**
     * Sanitize string to remove special characters from the input and keep it alphanumeric.
     *
     * @param input the input
     * @return the string
     */
    String sanitize(@NotBlank String input);

    /**
     * Generates hash for a directory
     *
     * @param path the directory path
     * @return the hash for the directory
     * @throws IOException              if problem accessing the directory
     * @throws NoSuchAlgorithmException if the algorithm is not found
     */
    String getHashForDirectory(String path) throws IOException, NoSuchAlgorithmException;

    /**
     * Validates if the current commerce code is deployed on Model-t
     *
     * @return true if deployed on model-t, false otherwise
     */
    boolean isDeployedOnModelT();

    /**
     * Tells if the checkhash is enabled for easy extension framework.
     *
     * @return true of enabled, false otherwise
     */
    boolean isEasyRepositoryCheckHashEnabled();

    /**
     * Tells if the checkhash is enabled for easy extension framework.
     *
     * @return true of enabled, false otherwise
     */
    boolean isEasyExtensionCheckHashEnabled();

    /**
     * Retrieves the deployed easy version
     */
    String getDeployedEasyVersion();
}

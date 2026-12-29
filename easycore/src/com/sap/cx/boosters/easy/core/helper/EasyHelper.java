/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

import jakarta.validation.constraints.NotBlank;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * The interface Easy core helper.
 */
public interface EasyHelper {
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
     * @param extension the easy extension
     * @return the installation directory
     */
    String getInstallationDirectory(EasyExtensionModel extension);

    /**
     * Gets the installation directory for an event. While a cluster uninstalls an extension, one node can already have
     * marked it as not installed when another node starts. The other node still needs the directory.
     *
     * @param event the event of an easy extension
     * @return the directory where the extension is installed, or was installed before this uninstallation
     */
    String getInstallationDirectory(EasyEventModel event);

    /**
     * Gets available version directory.
     *
     * @param extension the easy extension
     * @return the available version directory
     */
    String getAvailableVersionDirectory(EasyExtensionModel extension);

    /**
     * Gets the directory of the version that an event installs. While a cluster installs an extension, the master node
     * can already have changed its phase when another node starts. The other node still needs the same directory.
     *
     * @param event the event of an easy extension
     * @return the directory of the version that is installed by this event
     */
    String getAvailableVersionDirectory(EasyEventModel event);

    /**
     * Gets repository directory.
     *
     * @param extension the easy extension
     * @return the repository directory
     */
    String getRepositoryDirectory(EasyExtensionModel extension);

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
    EasyExtension parseEasyExtension(File easyExtensionDir) throws IOException;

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
     */
    String getHashForDirectory(String path);


    /**
     * Gets the current phase (flip/flop) of the extension based on the provided version type.
     *
     * @param extension the easy extension model
     * @param type      the extension version type
     * @return the phase of the extension (flip/flop)
     */
    String getPhase(EasyExtensionModel extension, ExtensionVersionType type);


}

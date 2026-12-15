package com.sap.cx.boosters.easy.core.helper;

import com.sap.cx.boosters.easy.core.data.EasyExtension;

import java.io.File;

public interface EasyConfigurationHelper {

    /**
     * provides the flat to indicate if easy is enabled
     *
     * @return true if easy is enabled
     */
    boolean easyEnabled();

    /**
     * Checks if the easy extension available at a directory is supported on current deployed easy version
     *
     * @param extension the easy extension
     * @return true if supported, false otherwise
     */
    boolean isExtensionSupportedWithDeployedEasyVersion(EasyExtension extension);

    /**
     * Checks if an easy version supported on current deployment
     *
     * @param easyVersion the easy version
     * @return true if supported, false otherwise
     */
    boolean isSupportedEasyVersion(Object easyVersion);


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

    /**
     * Gets repository base directory.
     *
     * @return the repository base directory
     */
    String getRepositoryBaseDirectory();

    /**
     * Gets installed repository base directory.
     *
     * @return the installed base directory
     */
    File getInstalledBaseEasyDirectory();

    boolean isAzureBlobMediaStorageStrategyUsed();

}

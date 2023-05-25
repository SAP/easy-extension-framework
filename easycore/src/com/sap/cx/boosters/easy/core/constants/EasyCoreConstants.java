/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.constants;

/**
 * Global class for all Easycore constants. You can add global constants for your extension into this class.
 */
public final class EasyCoreConstants extends GeneratedEasyCoreConstants {
    /**
     * The constant EXTENSIONNAME.
     */
    public static final String EXTENSIONNAME = "easycore";

    /**
     * The constant CLOUD_AZURE_BLOB_STORAGE_STRATEGY.
     */
    public static final String CLOUD_AZURE_BLOB_STORAGE_STRATEGY = "cloudAzureBlobStorageStrategy";

    /**
     * The constant CLOUD_AZURE_BLOB_STORAGE_STRATEGY.
     */
    public static final String MEDIA_DEFAULT_STORAGE_STRATEGY = "media.default.storage.strategy";

    /**
     * The constant BASE_INSTALLATION_DIR.
     */
    public static final String BASE_INSTALLATION_DIR = "easy";

    /**
     * The constant AVAILABLE.
     */
    public static final String AVAILABLE = "available";

    /**
     * The constant INSTALLED.
     */
    public static final String INSTALLED = "installed";

    /**
     * The constant EASY_EXTENSIONS_DIR.
     */
    public static final String EASY_EXTENSIONS_DIR = "easy_extensions";

    /**
     * The constant CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED.
     */
    public static final String CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED = "easy.applicationcontext.include.enabled";

    /**
     * The constant CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST.
     */
    public static final String CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST = "easy.applicationcontext.include.list";

    /**
     * The constant EASY_BASE_DATA_DIRECTORY.
     */
    public static final String CONFIG_EASY_BASE_DATA_DIRECTORY = "easy.baseDataDirectory";

    /**
     * The constant EASY_BASE_DATA_DIRECTORY.
     */
    public static final String CONFIG_EASY_REINSTALL_ON_STARTUP_ENABLED = "easy.reinstallOnStartup.enabled";

    /**
     * The constant EASY_BEANS_GROOVY.
     */
    public static final String EASY_BEANS_GROOVY = "EasyBeans.groovy";

    /**
     * The constant EASY_JSON_FILENAME.
     */
    public static final String EASY_JSON_FILENAME = "easy.json";

    /**
     * The constant EASY_ENABLED.
     */
    public static final String EASY_ENABLED = "easy.enabled";

    /**
     * The constant EASY_PROPERTIES_FILENAME.
     */
    public static final String EASY_PROPERTIES_FILENAME = "easy.properties";

    /**
     * The constant EASY_IMPEX_FILENAME.
     */
    public static final String EASY_IMPEX_FILENAME = "easy.impex";

    /**
     * The constant OBJECTS.
     */
    public static final String OBJECTS = "objects";

    /** The COMMERCE constant */
    public static final String COMMERCE = "commerce";

    /** The EASY constant */
    public static final String EASY = "easy";

    /** The REQUIRES constant */
    public static final String REQUIRES = "requires";

    /** The GROOVY_TEST_PATH constant */
    public static final String GROOVY_TEST_PATH = "groovy_test_path";

    /** The GROOVY_MAIN_PATH constant */
    public static final String GROOVY_MAIN_PATH = "groovy_main_path";

    /** The VERSION constant */
    public static final String VERSION = "version";
    public static final String EASY_VALIDATE_EASY_VERSION = "easy.validate.easy.version";

    public static final String SUPPORTED_EASY_VERSIONS = "easy.supported.versions";
    public static final String LOCAL_EVENT_CODE_FORMAT = "%s-%s";

    private EasyCoreConstants() {
        //empty to avoid instantiating this constant class
    }

    /**
     * The enum Git status.
     */
    public enum GIT_STATUS {
        /**
         * Done git status.
         */
        DONE,
        /**
         * Invalid url git status.
         */
        INVALID_URL,
        /**
         * Branch not found git status.
         */
        BRANCH_NOT_FOUND,
        /**
         * Authentication required git status.
         */
        AUTHENTICATION_REQUIRED,
        /**
         * Not authorized git status.
         */
        NOT_AUTHORIZED,
        /**
         * Error git status.
         */
        ERROR,
        /**
         * Unknown git status.
         */
        UNKNOWN
    }
}

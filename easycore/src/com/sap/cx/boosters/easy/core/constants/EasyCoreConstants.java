/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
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
     * The constant CONFIG_EASY_REPOSITORY_URL.
     */
    public static final String CONFIG_EASY_REPOSITORY_URL = "easy.repository.url";
    /**
     * The constant CONFIG_EASY_REPOSITORY_BRANCH.
     */
    public static final String CONFIG_EASY_REPOSITORY_BRANCH = "easy.repository.branch";
    /**
     * The constant CONFIG_EASY_REPOSITORY_USERID.
     */
    public static final String CONFIG_EASY_REPOSITORY_USERID = "easy.repository.login";
    /**
     * The constant CONFIG_EASY_REPOSITORY_SECRET.
     */
    public static final String CONFIG_EASY_REPOSITORY_SECRET = "easy.repository.secret";
    /**
     * The constant CONFIG_EASY_REPOSITORY_VALIDATED.
     */
    public static final String CONFIG_EASY_REPOSITORY_VALIDATED = "easy.repository.validated";
    /**
     * The constant CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED.
     */
    public static final String CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED = "easy.loadextensions.startup.enabled";
    /**
     * The constant CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM.
     */
    public static final String CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM = "easy.loadextensions.parrallelism";
    /**
     * The constant CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED.
     */
    public static final String CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED = "easy.applicationcontext.include.enabled";
    /**
     * The constant CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST.
     */
    public static final String CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST = "easy.applicationcontext.include.list";
    /**
     * The constant CONFIG_EASY_BO_VALIDATION.
     */
    public static final String CONFIG_EASY_BO_VALIDATION = "easy_repository_validation";
    /**
     * The constant CONFIG_EASY_BO_VALIDATION_ERROR.
     */
    public static final String CONFIG_EASY_BO_VALIDATION_ERROR = "easy.git.repository.validation.error";

    /**
     * The constant CONFIG_EASY_BO_VALIDATION_ERROR_COULD_NOT_CONNECT.
     */
    public static final String CONFIG_EASY_BO_VALIDATION_ERROR_COULD_NOT_CONNECT =
            "easy.git.repository.validation.error.could.not.connect";
    /**
     * The constant CONFIG_EASY_BO_VALIDATION_OK.
     */
    public static final String CONFIG_EASY_BO_VALIDATION_OK = "easy_repository_validation_ok";
    /**
     * The constant EASY_BEANS_GROOVY.
     */
    public static final String EASY_BEANS_GROOVY = "EasyBeans.groovy";
    /**
     * The constant EASY_JSON_FILENAME.
     */
    public static final String EASY_JSON_FILENAME = "easy.json";
    /**
     * The constant EASY_PROPERTIES_FILENAME.
     */
    public static final String EASY_PROPERTIES_FILENAME = "easy.properties";
    /**
     * The constant EASY_IMPEX_FILENAME.
     */
    public static final String EASY_IMPEX_FILENAME = "easy.impex";

    /**
     * The constant EASY_IMPEX_FILENAME.
     */
    public static final String EASY_IMPEX_DIR = "impex";

    /**
     * The constant DEFAULT_CLUSTER_ID.
     */
    public static final String DEFAULT_CLUSTER_ID = "0";
    /**
     * The constant CLUSTER_ID.
     */
    public static final String CLUSTER_ID = "cluster.id";
    /**
     * The constant OBJECTS.
     */
    public static final String OBJECTS = "objects";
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

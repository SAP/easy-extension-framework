/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.constants;

/**
 * Global class for all Easycore constants. You can add global constants for your extension into this class.
 */
public final class EasyCoreConstants extends GeneratedEasyCoreConstants
{
	public static final String EXTENSIONNAME = "easycore";

	private EasyCoreConstants()
	{
		//empty to avoid instantiating this constant class
	}

	public enum GIT_STATUS
	{
		DONE, INVALID_URL, BRANCH_NOT_FOUND, AUTHENTICATION_REQUIRED, NOT_AUTHORIZED
	}

	public static final String CONFIG_EASY_REPOSITORY_URL = "easy.repository.url";
	public static final String CONFIG_EASY_REPOSITORY_BRANCH = "easy.repository.branch";
	public static final String CONFIG_EASY_REPOSITORY_USERID = "easy.repository.login";
	public static final String CONFIG_EASY_REPOSITORY_SECRET = "easy.repository.secret";
	public static final String CONFIG_EASY_REPOSITORY_VALIDATED = "easy.repository.validated";
	public static final String CONFIG_EASY_LOADEXTENSIONS_STARTUP_ENABLED = "easy.loadextensions.startup.enabled";
	public static final String CONFIG_EASY_LOADEXTENSIONS_PARRALLELISM = "easy.loadextensions.parrallelism";
	public static final String CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_ENABLED = "easy.applicationcontext.include.enabled";
	public static final String CONFIG_EASY_APPLICATIONCONTEXT_INCLUDE_LIST = "easy.applicationcontext.include.list";
	public static final String CONFIG_EASY_BO_VALIDATION = "easy_repository_validation";
	public static final String CONFIG_EASY_BO_VALIDATION_ERROR = "easy_repository_validation_error";
	public static final String CONFIG_EASY_BO_VALIDATION_OK = "easy_repository_validation_ok";

	public static final String EASY_BEANS_GROOVY = "EasyBeans.groovy";
	public static final String EASY_JSON_FILENAME = "easy.json";
	public static final String EASY_PROPERTIES_FILENAME = "easy.properties";
	public static final String EASY_IMPEX_FILENAME = "easy.impex";
	public static final boolean PULL_REPO_DISABLED = false;
	public static final boolean INIT_PROPERTIES_ENABLED = true;
	public static final boolean INIT_PROPERTIES_DISABLED = false;
	public static final boolean LOAD_BEANS_ENABLED = true;
	public static final boolean LOAD_BEANS_DISABLED = false;
	public static final boolean INIT_SCRIPTS_ENABLED = true;
	public static final boolean INIT_SCRIPTS_DISABLED = false;
	public static final boolean INIT_IMPEX_ENABLED = true;
	public static final boolean INIT_IMPEX_DISABLED = false;
	public static final String DEFAULT_CLUSTER_ID = "0";
	public static final String CLUSTER_ID = "cluster.id";
}

/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easycore.constants;

/**
 * Global class for all Easycore constants. You can add global constants for your extension into this class.
 */
public final class EasyCoreConstants extends GeneratedEasycoreConstants
{
	public static final String EXTENSIONNAME = "easycore";

	private EasyCoreConstants()
	{
		//empty to avoid instantiating this constant class
	}

	public static enum GIT_STATUS
	{
		DONE, INVALID_URI, BRANCH_NOT_FOUND, AUTHENTICATION_REQUIRED
	};

}

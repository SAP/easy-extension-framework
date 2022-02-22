/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.constants;

/**
 * Global class for all EasyRest constants. You can add global constants for your extension into this class.
 */
public final class EasyRestConstants extends GeneratedEasyRestConstants
{
	public static final String EXTENSIONNAME = "easyrest";

	private EasyRestConstants()
	{
		//empty to avoid instantiating this constant class
	}

	// implement here constants used by this extension

	public static final String PLATFORM_LOGO_CODE = "easyrestPlatformLogo";
	public static final int ITEM_TYPE_CODE_EASYREST = 21000;

	public static final String EASY_REST_HTTP_CACHE = "easyrest.http.cache";
	public static final String DEFAULT_EASY_REST_HTTP_CACHE = "no-cache";

	public static final int DEFAULT_MAX_ELEMENTS_IN_CACHE = 1000;

}

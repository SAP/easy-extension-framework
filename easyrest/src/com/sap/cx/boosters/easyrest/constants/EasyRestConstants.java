/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.constants;

/**
 * Global class for all EasyRest constants. You can add global constants for your extension into this class.
 */
@SuppressWarnings("deprecation")
public final class EasyrestConstants extends GeneratedEasyrestConstants {
    public static final String EXTENSIONNAME = "easyrest";

    private EasyrestConstants() {
        //empty to avoid instantiating this constant class
    }

    // implement here constants used by this extension

    public static final int ITEM_TYPE_CODE_EASYREST = 21000;

    public static final int DEFAULT_MAX_ELEMENTS_IN_CACHE = 1000;

}

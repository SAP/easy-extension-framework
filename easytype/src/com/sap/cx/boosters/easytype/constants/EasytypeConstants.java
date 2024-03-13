/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.constants;

/**
 * Global class for all Easytype constants. You can add global constants for your extension into this class.
 */
public final class EasytypeConstants extends GeneratedEasytypeConstants {
    /**
     * The constant EXTENSIONNAME.
     */
    public static final String EXTENSIONNAME = "easytype";

    /**
     * The constant GENERIC_ITEM_PERSISTENCE_CLASS.
     */
    public static final String GENERIC_ITEM_PERSISTENCE_CLASS = "de.hybris.platform.persistence.GenericItem";

    /**
     * The constant LINK_PERSISTENCE_CLASS.
     */
    public static final String LINK_PERSISTENCE_CLASS = "de.hybris.platform.persistence.link.Link";


    /**
     * The constant DEFAULT_PERSISTENCE_PACKAGE.
     */
    public static final String DEFAULT_PERSISTENCE_PACKAGE = "de.hybris.platform.persistence";


    /**
     * The constant LINK_PERSISTENCE_PACKAGE.
     */
    public static final String LINK_PERSISTENCE_PACKAGE = "de.hybris.platform.persistence.link";

    /**
     * The constant TABLE_NAME.
     */
    public static final String PERSISTENCE_TYPE_PROPERTY = "property";
    /**
     * The constant TABLE_NAME.
     */
    public static final String PERSISTENCE_TYPE_DYNAMIC = "dynamic";
    /**
     * The constant GENERIC_ITEM.
     */
    public static final String GENERIC_ITEM = "GenericItem";

    /**
     * The constant DEPLOYMENT_TYPECODE_OFFSET.
     */
    public static final String DEPLOYMENT_TYPECODE_MIN = "easytype.deploymentTypeCode.min";

    /**
     * The constant DEPLOYMENT_TYPECODE_INCREMENT.
     */
    public static final String DEPLOYMENT_TYPECODE_MAX = "easytype.deploymentTypeCode.max";

    public static final String EASY_TYPE_JSON_FILENAME = "easytypes.json";

    private EasytypeConstants() {
        //empty to avoid instantiating this constant class
    }

    // implement here constants used by this extension
}

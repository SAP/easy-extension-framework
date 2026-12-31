/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype;

import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;

/**
 * Removes dynamic attributes that no extension uses any more. Their handler is a bean of the extension. Without this bean
 * SAP Commerce can neither create nor load an item of the type.
 */
public interface EasyDynamicAttributeService {

    /**
     * Removes the dynamic attributes of the installed version that are no dynamic attributes of the next version.
     * Persistent attributes stay, because they have data.
     *
     * @param installed the types of the installed version
     * @param next      the types of the version that replaces it, or null if the extension is uninstalled
     */
    void removeUnused(EasyTypeDefinition installed, EasyTypeDefinition next);

}

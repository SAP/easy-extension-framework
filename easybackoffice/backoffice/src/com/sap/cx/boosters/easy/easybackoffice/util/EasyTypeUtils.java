/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.util;

import com.hybris.cockpitng.core.util.impl.DefaultTypeUtils;
import com.sap.cx.boosters.easy.core.easytype.utils.EasyTypesRegistry;

public class EasyTypeUtils extends DefaultTypeUtils {

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    protected Class loadClass(String type, ClassLoader loader) {
        return easyTypesRegistry.loadClass(type, loader);
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }
}

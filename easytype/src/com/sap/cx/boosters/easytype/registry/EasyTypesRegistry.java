/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry;

import java.util.Set;

public interface EasyTypesRegistry {
    Class<?> loadClass(String type, final ClassLoader loader);

    void registerClass(String type, Class<?> easyClass);

    void registerEasyType(String type);

    Set<String> getEasyTypes();
}

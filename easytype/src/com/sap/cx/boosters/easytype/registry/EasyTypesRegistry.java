/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry;

import de.hybris.platform.servicelayer.model.AbstractItemModel;

import java.util.Set;

/**
 * The interface Easy types registry.
 */
public interface EasyTypesRegistry {
    /**
     * Load class class.
     *
     * @param type   the type
     * @param loader the loader
     *
     * @return the class
     */
    Class<?> loadClass(String type, final ClassLoader loader);

    /**
     * Register class.
     *
     * @param type      the type
     * @param easyClass the easy class
     */
    void registerClass(String type, String easyClass);

    void registerClass(Class easyClass);

    /**
     * Unregister class.
     *
     * @param type      the type
     */
    void unregisterClass(String type);

    /**
     * Register easy type.
     *
     * @param type the type
     */
    void registerEasyType(String type);

    /**
     * Unregister easy type.
     *
     * @param type the type
     */
    void unregisterEasyType(String type);

    /**
     * Gets easy types.
     *
     * @return the easy types
     */
    Set<String> getEasyTypes();
}

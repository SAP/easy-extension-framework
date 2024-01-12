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
     * Load class.
     *
     * @param type   the type
     * @param loader the loader
     * @return the class
     */
    Class<?> loadClass(String type, final ClassLoader loader);

    /**
     * Register easy type.
     *
     * @param type the type
     */
    void registerEasyType(String type);

    /**
     * Gets easy types.
     *
     * @return the easy types
     */
    Set<String> getEasyTypes();


    /**
     * Returns the model class registered for type or null if not found
     *
     * @param type the type
     *
     * @return the model class registered for type
     */
    Class<? extends AbstractItemModel> getModelClass(String type);

}

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.servicelayer.model.AbstractItemModel;

import java.util.Map;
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
     *
     * Register easy type.
     *
     * @param type the type
     * @param modelClass the class
     */
    void registerEasyType(String type, Class<? extends ItemModel> modelClass);

    /**
     *
     * Groovy compiler tracks models classes that are being compiled
     *
     * @param type
     * @param modelClassName
     */
    void registerGroovyModelClass(String type, String modelClassName);

    /**
     * Gets easy types.
     *
     * @return the easy types
     */
    Map<String,String> getEasyTypes();


    /**
     * Returns the model class registered for type or null if not found
     *
     * @param type the type
     *
     * @return the model class registered for type
     */
    Class<? extends AbstractItemModel> getModelClass(String type);


    /**
     * Returns the easy class registry
     * @return
     */
    EasyClassesRegistry getEasyClassesRegistry();

}


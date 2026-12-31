/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.servicelayer.model.AbstractItemModel;

import java.util.Map;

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
     * Unregister easy type.
     *
     * @param type the type
     */
    void unregisterEasyType(String type);

    /**
     *
     * Register easy type.
     *
     * @param type       the type
     * @param modelClass the class
     */
    void registerEasyType(String type, Class<? extends ItemModel> modelClass);

    /**
     *
     * Groovy compiler tracks models classes that are being compiled
     *
     * @param type the type
     * @param modelClassName the model class name
     */
    void registerGroovyModelClass(String type, String modelClassName);

    /**
     * Unregister groovy model class - to be called when the model class is recompiled and the old class needs to be removed from the registry
     *
     * @param type the type
     */
    void unregisterGroovyModelClass(String type);

    /**
     * @param type the type
     * @return <code>true</code> if an extension has a model class for the type
     */
    boolean hasOwnModelClass(String type);

    /**
     * Gets easy types.
     *
     * @return the easy types
     */
    Map<String, String> getEasyTypes();


    /**
     * Returns the model class registered for type or null if not found
     *
     * @param type the type
     * @return the model class registered for type
     */
    Class<? extends AbstractItemModel> getModelClass(String type);


    /**
     * Returns the easy class registry
     *
     * @return the easy class registry
     */
    EasyClassesRegistry getEasyClassesRegistry();

    /**
     * Lets the models of a type and of its sub types read their attributes again. SAP Commerce only does this on the node
     * that changes an attribute, the other nodes would keep the old attributes and their handlers.
     *
     * @param type the code of an item type
     */
    void refreshAttributes(String type);
}

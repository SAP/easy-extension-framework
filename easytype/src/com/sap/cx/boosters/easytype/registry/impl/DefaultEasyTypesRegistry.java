/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.regioncache.ConcurrentHashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Default easy types registry.
 */
public class DefaultEasyTypesRegistry implements EasyTypesRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyTypesRegistry.class);

    private final Map<String, Class<?>> easyClasses = new ConcurrentHashMap<>();

    private final Set<String> easyTypes = new ConcurrentHashSet<>();

    @Override
    public Class<?> loadClass(String type, final ClassLoader loader) {
        try {
            if(easyClasses.containsKey(type)){
                return easyClasses.get(type);
            }
            return loader.loadClass(type);
        } catch (final ClassNotFoundException exception) {
            if (LOG.isDebugEnabled()) {
                LOG.debug("Could not resolve type: {}", type, exception);
            } else {
                LOG.warn("Could not resolve type: {}", type);
            }
        }
        return null;
    }

    @Override
    public void registerClass(String type, Class<?> easyClass){
        easyClasses.putIfAbsent(type, easyClass);
    }

    /**
     * @param type      the type
     */
    @Override
    public void unregisterClass(String type) {
        easyClasses.remove(type);
    }

    @Override
    public void registerEasyType(String type) {
        easyTypes.add(type);
    }

    /**
     * @param type the type
     */
    @Override
    public void unregisterEasyType(String type) {
        easyTypes.remove(type);
    }

    @Override
    public Set<String> getEasyTypes() {
        return this.easyTypes;
    }

}

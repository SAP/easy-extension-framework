/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.easytype.utils.impl;

import com.sap.cx.boosters.easy.core.easytype.utils.EasyTypesRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DefaultEasyTypesRegistry implements EasyTypesRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyTypesRegistry.class);

    private final Map<String, Class<?>> easyClasses = new ConcurrentHashMap<>();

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

}

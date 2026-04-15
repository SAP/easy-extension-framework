/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.ordersplitting.model.StockLevelModel;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link EasyTypesRegistry} / {@link DefaultEasyTypesRegistry}.
 * <p>
 * Validates type registration and look-up through the live Spring application context.
 * </p>
 */
@IntegrationTest
public class DefaultEasyTypesRegistryIntegrationTest extends ServicelayerJUnit5BaseTest {

    @Resource
    private EasyTypesRegistry easyTypesRegistry;

    @Test
    void getEasyTypes_initiallyReturnsNonNullMap() {
        Map<String, String> types = easyTypesRegistry.getEasyTypes();
        assertNotNull(types, "getEasyTypes() must not return null");
    }

    @Test
    void registerEasyType_withModelClass_shouldAppearInGetEasyTypes() {
        String typeCode = "StockLevel";

        easyTypesRegistry.registerEasyType(typeCode, StockLevelModel.class);

        try {
            Map<String, String> types = easyTypesRegistry.getEasyTypes();
            assertTrue(types.containsKey(typeCode), "Registered type must appear in getEasyTypes()");
            assertEquals(StockLevelModel.class.getName(), types.get(typeCode));
        } finally {
            easyTypesRegistry.unregisterEasyType(typeCode);
        }
    }

    @Test
    void registerEasyType_withModelClass_getModelClass_shouldReturnRegisteredClass() {
        String typeCode = "StockLevel";

        easyTypesRegistry.registerEasyType(typeCode, StockLevelModel.class);

        try {
            Class<?> modelClass = easyTypesRegistry.getModelClass(typeCode);
            assertNotNull(modelClass, "getModelClass() must return registered class");
            assertEquals(StockLevelModel.class, modelClass);
        } finally {
            easyTypesRegistry.unregisterEasyType(typeCode);
        }
    }

    @Test
    void getModelClass_forUnregisteredType_shouldReturnNull() {
        Class<?> modelClass = easyTypesRegistry.getModelClass("NonExistentType_12345");
        assertNull(modelClass, "Unknown type must return null model class");
    }

    @Test
    void registerGroovyModelClass_shouldBeRememberedForLaterRegistration() {
        String typeCode = "StockLevel";
        String modelClassName = "com.example.GroovyStockLevelModel";

        easyTypesRegistry.registerGroovyModelClass(typeCode, modelClassName);
        easyTypesRegistry.registerEasyType(typeCode);

        try {
            Map<String, String> types = easyTypesRegistry.getEasyTypes();
            assertTrue(types.containsKey(typeCode), "Type must be registered after registerEasyType()");
        } finally {
            easyTypesRegistry.unregisterGroovyModelClass(typeCode);
            easyTypesRegistry.unregisterEasyType(typeCode);
        }
    }
}


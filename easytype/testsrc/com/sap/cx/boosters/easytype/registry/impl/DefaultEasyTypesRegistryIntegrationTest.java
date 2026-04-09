/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Integration tests for {@link EasyTypesRegistry} / {@link DefaultEasyTypesRegistry}.
 * <p>
 * Validates type registration and look-up through the live Spring application context.
 * </p>
 */
@IntegrationTest
public class DefaultEasyTypesRegistryIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyTypesRegistry easyTypesRegistry;

    @Test
    public void getEasyTypes_initiallyReturnsNonNullMap() {
        Map<String, String> types = easyTypesRegistry.getEasyTypes();
        assertNotNull("getEasyTypes() must not return null", types);
    }

    @Test
    public void registerEasyType_withModelClass_shouldAppearInGetEasyTypes() {
        String typeCode = "Product"; // a well-known SAP Commerce platform type

        easyTypesRegistry.registerEasyType(typeCode, ItemModel.class);

        Map<String, String> types = easyTypesRegistry.getEasyTypes();
        assertTrue("Registered type must appear in getEasyTypes()", types.containsKey(typeCode));
        assertEquals(ItemModel.class.getName(), types.get(typeCode));
    }

    @Test
    public void registerEasyType_withModelClass_getModelClass_shouldReturnRegisteredClass() {
        String typeCode = "Product";

        easyTypesRegistry.registerEasyType(typeCode, ItemModel.class);

        Class<?> modelClass = easyTypesRegistry.getModelClass(typeCode);
        assertNotNull("getModelClass() must return registered class", modelClass);
        assertEquals(ItemModel.class, modelClass);
    }

    @Test
    public void getModelClass_forUnregisteredType_shouldReturnNull() {
        Class<?> modelClass = easyTypesRegistry.getModelClass("NonExistentType_12345");
        assertNull("Unknown type must return null model class", modelClass);
    }

    @Test
    public void registerGroovyModelClass_shouldBeRememberedForLaterRegistration() {
        // Use a real platform type code so the type system lookup in registerEasyType() succeeds.
        // The Groovy model class name is stored by registerGroovyModelClass() and picked up
        // when registerEasyType() is called — even if the Groovy class cannot be loaded from
        // the test classpath (the type code is still stored in easyTypes).
        String typeCode = "Product";
        String modelClassName = "com.example.GroovyProductModel";

        easyTypesRegistry.registerGroovyModelClass(typeCode, modelClassName);
        easyTypesRegistry.registerEasyType(typeCode);

        Map<String, String> types = easyTypesRegistry.getEasyTypes();
        assertTrue("Type must be registered after registerEasyType()", types.containsKey(typeCode));
    }
}


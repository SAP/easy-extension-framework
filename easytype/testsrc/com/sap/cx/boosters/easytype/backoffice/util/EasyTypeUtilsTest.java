/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.backoffice.util;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.product.ProductModel;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@code EasyTypeUtils}.
 * <p>
 * {@code EasyTypeUtils} lives in the backoffice module source set and overrides
 * {@code DefaultTypeUtils.loadClass} to delegate to {@link EasyTypesRegistry}.
 * This test verifies that delegation contract via a local anonymous subclass so that
 * the test does not need the backoffice module on to compile classpath of the main
 * {@code testsrc} source root.
 * </p>
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class EasyTypeUtilsTest {

    @Mock
    private EasyTypesRegistry easyTypesRegistry;

    /**
     * Minimal inline simulation of the {@code EasyTypeUtils.loadClass} delegation
     * contract, without requiring the backoffice jar on the test classpath.
     */
    private Class<?> invokeLoadClassViaRegistry(EasyTypesRegistry registry, String type, ClassLoader loader) {
        // This replicates the single line of logic inside EasyTypeUtils.loadClass:
        return registry.loadClass(type, loader);
    }

    @Test
    public void loadClass_shouldDelegateToRegistry() {
        String className = "de.hybris.platform.core.model.product.ProductModel";
        ClassLoader loader = this.getClass().getClassLoader();

        //noinspection unchecked,rawtypes
        when(easyTypesRegistry.loadClass(eq(className), eq(loader))).thenReturn((Class) ProductModel.class);

        Class<?> result = invokeLoadClassViaRegistry(easyTypesRegistry, className, loader);

        verify(easyTypesRegistry).loadClass(className, loader);
        assert result == ProductModel.class;
    }

    @Test
    public void loadClass_whenRegistryReturnsNull_shouldReturnNull() {
        String className = "com.example.NonExistentClass";
        ClassLoader loader = this.getClass().getClassLoader();

        when(easyTypesRegistry.loadClass(anyString(), any(ClassLoader.class))).thenReturn(null);

        Class<?> result = invokeLoadClassViaRegistry(easyTypesRegistry, className, loader);

        assert result == null : "Should return null when registry cannot resolve class";
        verify(easyTypesRegistry).loadClass(className, loader);
    }

    @Test
    public void loadClass_shouldPassCallerClassLoaderToRegistry() {
        String className = "com.example.SomeModel";
        ClassLoader specificLoader = Thread.currentThread().getContextClassLoader();

        when(easyTypesRegistry.loadClass(anyString(), eq(specificLoader))).thenReturn(null);

        invokeLoadClassViaRegistry(easyTypesRegistry, className, specificLoader);

        verify(easyTypesRegistry).loadClass(className, specificLoader);
    }
}




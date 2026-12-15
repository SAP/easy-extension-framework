/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.backoffice.util;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
@UnitTest
@ExtendWith(MockitoExtension.class)
class EasyTypeUtilsTest {

    private EasyTypeUtils easyTypeUtils;

    @Mock
    private EasyTypesRegistry easyTypesRegistry;

    @BeforeEach
    void setUp() {
        easyTypeUtils = new EasyTypeUtils();
        easyTypeUtils.setEasyTypesRegistry(easyTypesRegistry);
    }

    // -----------------------------------------------------------------------
    // loadClass — delegates to EasyTypesRegistry
    // -----------------------------------------------------------------------

    @Test
    void loadClass_shouldDelegateToRegistry() {
        final String type = "MyCustomType";
        final var customTypeClass = mock(Class.class);
        final ClassLoader loader = Thread.currentThread().getContextClassLoader();
        when(easyTypesRegistry.loadClass(type, loader)).thenReturn(customTypeClass);

        Class<?> result = easyTypeUtils.loadClass(type, loader);

        assertEquals(customTypeClass, result);
        verify(easyTypesRegistry).loadClass(type, loader);
    }

    @Test
    void loadClass_whenRegistryReturnsNull_shouldReturnNull() {
        final String type = "UnknownType";
        final ClassLoader loader = Thread.currentThread().getContextClassLoader();
        when(easyTypesRegistry.loadClass(type, loader)).thenReturn(null);

        Class<?> result = easyTypeUtils.loadClass(type, loader);

        assertNull(result);
        verify(easyTypesRegistry).loadClass(type, loader);
    }

    @Test
    void loadClass_withNullLoader_shouldForwardNullToRegistry() {
        final String type = "MyCustomType";
        final var customTypeClass = mock(Class.class);
        when(easyTypesRegistry.loadClass(type, null)).thenReturn(customTypeClass);

        Class<?> result = easyTypeUtils.loadClass(type, null);

        assertEquals(customTypeClass, result);
        verify(easyTypesRegistry).loadClass(type, null);
    }

    @Test
    void loadClass_withNullType_shouldForwardNullToRegistry() {
        final ClassLoader loader = Thread.currentThread().getContextClassLoader();
        when(easyTypesRegistry.loadClass(null, loader)).thenReturn(null);

        Class<?> result = easyTypeUtils.loadClass(null, loader);

        assertNull(result);
        verify(easyTypesRegistry).loadClass(null, loader);
    }

    // -----------------------------------------------------------------------
    // setEasyTypesRegistry — setter wires the dependency correctly
    // -----------------------------------------------------------------------

    @Test
    void setEasyTypesRegistry_shouldWireRegistryUsedByLoadClass() {
        final String type = "AnotherType";
        final var customTypeClass = mock(Class.class);
        final ClassLoader loader = ClassLoader.getSystemClassLoader();
        when(easyTypesRegistry.loadClass(type, loader)).thenReturn(customTypeClass);

        // Re-set the same mock to confirm the setter has effect
        easyTypeUtils.setEasyTypesRegistry(easyTypesRegistry);

        Class<?> result = easyTypeUtils.loadClass(type, loader);

        assertEquals(customTypeClass, result);
    }
}


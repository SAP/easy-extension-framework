/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.product.ProductModel;
import de.hybris.platform.servicelayer.ServicelayerTest;
import org.junit.Test;

import jakarta.annotation.Resource;

import static org.junit.Assert.*;

/**
 * The type Default easy types registry test.
 */
@IntegrationTest
public class DefaultEasyTypesRegistryTest extends ServicelayerTest {

    @Resource
    private EasyTypesRegistry easyTypesRegistry;

    @Resource
    private EasyClassesRegistry easyClassesRegistry;

    /**
     * Test load class platform class.
     */
    @Test
    public void testLoadClassPlatformClass() {
        String className = "de.hybris.platform.core.model.product.ProductModel";
        Class<?> loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
        assertTrue(loadedClass.isAssignableFrom(ProductModel.class));
    }

    /**
     * Test load class custom type class.
     */
    @Test
    public void testLoadClassCustomTypeClass() {
        String classContent = """
                package com.sap.cx.boosters.easy.core.easytype.utils.impl
                 class CustomTypeModel{
                    public static final String CODE = "code"

                    String getCode()
                    {
                        return this.getCode()
                    }

                    void setCode(final String value)
                    {
                        this.setCode(value)
                    }
                }""";
        String className = "com.sap.cx.boosters.easy.core.easytype.utils.impl.CustomTypeModel";
        Class<?> loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
        assertNull(loadedClass);
        easyClassesRegistry.getGroovyClassLoader().parseClass(classContent);
        loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
        assertNotNull(loadedClass);
    }
}

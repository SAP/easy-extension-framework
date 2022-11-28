/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.product.ProductModel;
import de.hybris.platform.servicelayer.ServicelayerTest;
import groovy.lang.GroovyClassLoader;
import org.junit.Test;

import javax.annotation.Resource;
import java.io.IOException;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The type Default easy types registry test.
 */
@IntegrationTest
public class DefaultEasyTypesRegistryTest extends ServicelayerTest {

    @Resource
    private EasyTypesRegistry easyTypesRegistry;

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
     *
     * @throws IOException the io exception
     */
    @Test
    public void testLoadClassCustomTypeClass() throws IOException {
        String classContent = "package com.sap.cx.boosters.easy.core.easytype.utils.impl" +
                "\n class CustomTypeModel{\n" +
                "    public static final String CODE = \"code\"\n" +
                "\n" +
                "    String getCode()\n" +
                "    {\n" +
                "        return this.getCode()\n" +
                "    }\n" +
                "\n" +
                "    void setCode(final String value)\n" +
                "    {\n" +
                "        this.setCode(value)\n" +
                "    }\n" +
                "}";
        String className = "com.sap.cx.boosters.easy.core.easytype.utils.impl.CustomTypeModel";
        Class<?> loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
        assertNull(loadedClass);
        try (GroovyClassLoader groovyClassLoader = new GroovyClassLoader(this.getClass().getClassLoader())) {
            easyTypesRegistry.registerClass(className, groovyClassLoader.parseClass(classContent));
            loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
            assertNotNull(loadedClass);
        }
    }
}
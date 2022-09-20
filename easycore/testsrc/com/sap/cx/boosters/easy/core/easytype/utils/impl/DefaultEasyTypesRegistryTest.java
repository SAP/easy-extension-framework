/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.easytype.utils.impl;

import com.sap.cx.boosters.easy.core.easytype.utils.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.product.ProductModel;
import de.hybris.platform.servicelayer.ServicelayerTest;
import org.junit.Test;

import javax.annotation.Resource;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@IntegrationTest
public class DefaultEasyTypesRegistryTest extends ServicelayerTest {

    @Resource
    private EasyTypesRegistry easyTypesRegistry;

    @Test
    public void testLoadClassPlatformClass() {
        String className = "de.hybris.platform.core.model.product.ProductModel";
        Class<?> loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
        assertTrue(loadedClass.isAssignableFrom(ProductModel.class));
    }

    @Test
    public void testLoadClassCustomTypeClass() {
        String className = "com.sap.cx.boosters.easy.core.easytype.utils.impl.CustomTypeModel";
        Class<?> loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
        assertNull(loadedClass);
        easyTypesRegistry.registerClass(className, CustomTypeModel.class);
        loadedClass = easyTypesRegistry.loadClass(className, this.getClass().getClassLoader());
        assertTrue(loadedClass.isAssignableFrom(CustomTypeModel.class));
    }
}
/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.converters;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/**
 * The type Easy extension model to entity converter unit test.
 */
@UnitTest
public class EasyExtensionModelToEntityConverterUnitTest {

    private Converter<EasyExtensionModel, EasyExtension> easyExtensionModelToEntityConverter;

    private EasyExtensionModel model;

    /**
     * Sets up.
     */
    @Before
    public void setUp() {
        easyExtensionModelToEntityConverter = new EasyExtensionModelToEntityConverter();
        model = mock(EasyExtensionModel.class);
        doReturn("testExtension").when(model).getId();
        doReturn("Test Extension").when(model).getName();
        doReturn("4dg89hd@0.0.1").when(model).getAvailableVersion();
        doReturn("353kj6@0.0.1").when(model).getInstalledVersion();
        doReturn("Test Extension Description").when(model).getDescription();
        doReturn("Init.groovy").when(model).getInit();
        doReturn("testIconPath").when(model).getIcon();
        doReturn("src/main/groovy").when(model).getGroovyMainPath();
        doReturn("src/test/groovy").when(model).getGroovyTestPath();
    }

    /**
     * Test convert.
     */
    @Test
    public void testConvert() {
        EasyExtension extension = easyExtensionModelToEntityConverter.convert(model);
        assertNotNull(extension);
        assertEquals(model.getId(), extension.getId());
        assertEquals(model.getName(), extension.getName());
        assertEquals(model.getAvailableVersion(), extension.getAvailableVersion());
        assertEquals(model.getInstalledVersion(), extension.getInstalledVersion());
        assertEquals(model.getDescription(), extension.getDescription());
        assertEquals(model.getInit(), extension.getInit());
        assertEquals(model.getIcon(), extension.getIcon());
        assertEquals(model.getGroovyMainPath(), extension.getGroovyMainPath());
        assertEquals(model.getGroovyTestPath(), extension.getGroovyTestPath());
    }

    /**
     * Test convert with target.
     */
    @Test
    public void testConvertWithTarget() {
        EasyExtension extension = easyExtensionModelToEntityConverter.convert(model, EasyExtension.instance());
        assertNotNull(extension);
        assertEquals(model.getId(), extension.getId());
        assertEquals(model.getName(), extension.getName());
        assertEquals(model.getAvailableVersion(), extension.getAvailableVersion());
        assertEquals(model.getInstalledVersion(), extension.getInstalledVersion());
        assertEquals(model.getDescription(), extension.getDescription());
        assertEquals(model.getInit(), extension.getInit());
        assertEquals(model.getIcon(), extension.getIcon());
        assertEquals(model.getGroovyMainPath(), extension.getGroovyMainPath());
        assertEquals(model.getGroovyTestPath(), extension.getGroovyTestPath());
    }

    /**
     * Test convert all.
     */
    @Test
    public void testConvertAll() {
        List<EasyExtension> extensions =
                Converters.convertAll(Collections.singletonList(model), easyExtensionModelToEntityConverter);
        assertNotNull(extensions);
        assertFalse(extensions.isEmpty());
        assertEquals(1, extensions.size());
        EasyExtension extension = extensions.get(0);
        assertEquals(model.getId(), extension.getId());
        assertEquals(model.getName(), extension.getName());
        assertEquals(model.getAvailableVersion(), extension.getAvailableVersion());
        assertEquals(model.getInstalledVersion(), extension.getInstalledVersion());
        assertEquals(model.getDescription(), extension.getDescription());
        assertEquals(model.getInit(), extension.getInit());
        assertEquals(model.getIcon(), extension.getIcon());
        assertEquals(model.getGroovyMainPath(), extension.getGroovyMainPath());
        assertEquals(model.getGroovyTestPath(), extension.getGroovyTestPath());
    }
}
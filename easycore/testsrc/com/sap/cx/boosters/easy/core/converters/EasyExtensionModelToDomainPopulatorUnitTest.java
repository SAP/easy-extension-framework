/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.converters;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.extension.converter.EasyExtensionModelToDomainPopulator;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.converters.Populator;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/**
 * The type Easy extension model to entity converter unit test.
 */
@UnitTest
public class EasyExtensionModelToDomainPopulatorUnitTest {

    private Populator<EasyExtensionModel, EasyExtension> easyExtensionModelToDomainPopulator;

    private EasyExtensionModel model;

    /**
     * Sets up.
     */
    @Before
    public void setUp() {
        easyExtensionModelToDomainPopulator = new EasyExtensionModelToDomainPopulator();
        model = mock(EasyExtensionModel.class);
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn("testExtension").when(model).getId();
        doReturn("Test Extension").when(model).getName();
        doReturn("4dg89hd@0.0.1").when(model).getAvailableVersion();
        doReturn("353kj6@0.0.1").when(model).getInstalledVersion();
        doReturn("Test Extension Description").when(model).getDescription();
        doReturn("Init.groovy").when(model).getInit();
        doReturn("testIconPath").when(model).getIcon();
        doReturn("src/main/groovy").when(model).getGroovyMainPath();
        doReturn("src/test/groovy").when(model).getGroovyTestPath();
        doReturn(repository).when(model).getRepository();
        doReturn("test-repository").when(repository).getCode();
    }

    /**
     * Test convert.
     */
    @Test
    public void testPopulate() {
        EasyExtension extension = EasyExtension.instance();
        easyExtensionModelToDomainPopulator.populate(model, extension);
        assertNotNull(extension);
        assertEquals(model.getId(), extension.getId());
        assertEquals(model.getName(), extension.getName());
        assertEquals(model.getAvailableVersion(), extension.getAvailableVersion());
        assertEquals(model.getInstalledVersion(), extension.getInstalledVersion());
        assertEquals(model.getDescription(), extension.getDescription());
        assertEquals(model.getInit(), extension.getInit());
        assertEquals(model.getIcon(), extension.getThumbnail());
        assertEquals(model.getGroovyMainPath(), extension.getGroovyMainPath());
        assertEquals(model.getGroovyTestPath(), extension.getGroovyTestPath());
    }
}
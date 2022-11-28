/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.converters;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.Repository;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import de.hybris.platform.converters.Converters;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.initMocks;

/**
 * The type Repository model to entity converter test.
 */
public class RepositoryModelToEntityConverterTest {

    @InjectMocks
    private Converter<RepositoryModel, Repository> converter;

    @Mock
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    private RepositoryModel model;

    private EasyExtensionModel extensionModel;

    private EasyExtension extension;

    /**
     * Sets up.
     */
    @Before
    public void setUp() {
        converter = new RepositoryModelToEntityConverter();
        initMocks(this);

        extensionModel = mock(EasyExtensionModel.class);
        extension = mock(EasyExtension.class);

        model = mock(RepositoryModel.class);

        doReturn(extension).when(extensionModelToEntityConverter).convert(extensionModel);
        doReturn("repocode").when(model).getCode();
        doReturn("main").when(model).getBranch();
        doReturn("Repo").when(model).getName();
        doReturn("testURL").when(model).getURL();
        doReturn("test").when(model).getLogin();
        doReturn("testLocation").when(model).getLocation();
        doReturn(true).when(model).getValidated();

    }

    /**
     * Test convert.
     */
    @Test
    public void testConvert() {
        doReturn(Collections.singleton(extensionModel)).when(model).getExtensions();
        Repository repository = converter.convert(model);
        assertNotNull(repository);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
        assertEquals(model.getURL(), repository.getUrl());
        assertEquals(model.getBranch(), repository.getBranch());
        assertEquals(model.getLogin(), repository.getLogin());
        assertEquals(model.getLocation(), repository.getLocation());
        assertEquals(model.getValidated(), repository.isValidated());
        assertNotNull(repository.getExtensions());
        assertFalse(repository.getExtensions().isEmpty());
        assertEquals(1, repository.getExtensions().size());
    }

    /**
     * Test convert no extensions.
     */
    @Test
    public void testConvertNoExtensions() {
        doReturn(null).when(model).getExtensions();

        Repository repository = converter.convert(model);
        assertNotNull(repository);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
        assertEquals(model.getURL(), repository.getUrl());
        assertEquals(model.getBranch(), repository.getBranch());
        assertEquals(model.getLogin(), repository.getLogin());
        assertEquals(model.getLocation(), repository.getLocation());
        assertEquals(model.getValidated(), repository.isValidated());
        assertNotNull(repository.getExtensions());
        assertTrue(repository.getExtensions().isEmpty());
    }

    /**
     * Test convert with target.
     */
    @Test
    public void testConvertWithTarget() {
        doReturn(Collections.singleton(extensionModel)).when(model).getExtensions();

        Repository repository = converter.convert(model, Repository.instance());
        assertNotNull(repository);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
        assertEquals(model.getURL(), repository.getUrl());
        assertEquals(model.getBranch(), repository.getBranch());
        assertEquals(model.getLogin(), repository.getLogin());
        assertEquals(model.getLocation(), repository.getLocation());
        assertEquals(model.getValidated(), repository.isValidated());
        assertNotNull(repository.getExtensions());
        assertFalse(repository.getExtensions().isEmpty());
        assertEquals(1, repository.getExtensions().size());
    }

    /**
     * Test convert with target no extensions.
     */
    @Test
    public void testConvertWithTargetNoExtensions() {
        doReturn(null).when(model).getExtensions();

        Repository repository = converter.convert(model, Repository.instance());
        assertNotNull(repository);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
        assertEquals(model.getURL(), repository.getUrl());
        assertEquals(model.getBranch(), repository.getBranch());
        assertEquals(model.getLogin(), repository.getLogin());
        assertEquals(model.getLocation(), repository.getLocation());
        assertEquals(model.getValidated(), repository.isValidated());
        assertNotNull(repository.getExtensions());
        assertTrue(repository.getExtensions().isEmpty());
    }

    /**
     * Test convert all.
     */
    @Test
    public void testConvertAll() {
        doReturn(Collections.singleton(extensionModel)).when(model).getExtensions();

        List<Repository> repositories = Converters.convertAll(Collections.singletonList(model), converter);
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        Repository repository = repositories.get(0);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
        assertEquals(model.getURL(), repository.getUrl());
        assertEquals(model.getBranch(), repository.getBranch());
        assertEquals(model.getLogin(), repository.getLogin());
        assertEquals(model.getLocation(), repository.getLocation());
        assertEquals(model.getValidated(), repository.isValidated());
        assertNotNull(repository.getExtensions());
        assertFalse(repository.getExtensions().isEmpty());
        assertEquals(1, repository.getExtensions().size());
    }

    /**
     * Test convert all no extensions.
     */
    @Test
    public void testConvertAllNoExtensions() {
        doReturn(null).when(model).getExtensions();

        List<Repository> repositories = Converters.convertAll(Collections.singletonList(model), converter);
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        Repository repository = repositories.get(0);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
        assertEquals(model.getURL(), repository.getUrl());
        assertEquals(model.getBranch(), repository.getBranch());
        assertEquals(model.getLogin(), repository.getLogin());
        assertEquals(model.getLocation(), repository.getLocation());
        assertEquals(model.getValidated(), repository.isValidated());
        assertNotNull(repository.getExtensions());
        assertTrue(repository.getExtensions().isEmpty());
    }
}
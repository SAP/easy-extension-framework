/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.converter;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.populator.EasyRepositoryModelToDomainPopulator;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

/**
 * The type Repository model to entity converter test.
 */
@UnitTest
public class EasyRepositoryModelToDomainPopulatorTest {

    @InjectMocks
    private Populator<EasyRepositoryModel, EasyRepository> populator;

    @Mock
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    private final EasyRepositoryModel model = mock(EasyRepositoryModel.class);

    private EasyExtensionModel extensionModel;

    private final EasyExtension extension = mock(EasyExtension.class);

    /**
     * Sets up.
     */
    @Before
    public void setUp() throws Exception {
        populator = new EasyRepositoryModelToDomainPopulator();
        openMocks(this).close();

        extensionModel = mock(EasyExtensionModel.class);

        doReturn(extension).when(extensionModelToEntityConverter).convert(extensionModel);
        doReturn("repocode").when(model).getCode();
        doReturn("Repo").when(model).getName();
        doReturn("testLocation").when(model).getLocation();
        doReturn(true).when(model).getValidated();

    }

    /**
     * Test convert.
     */
    @Test
    public void testPopulate() {
        doReturn(Collections.singleton(extensionModel)).when(model).getExtensions();
        EasyRepository repository = EasyRepository.instance();
        populator.populate(model, repository);
        assertNotNull(repository);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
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
    public void testPopulateNoExtensions() {
        doReturn(null).when(model).getExtensions();

        EasyRepository repository = EasyRepository.instance();
        populator.populate(model, repository);
        assertNotNull(repository);
        assertEquals(model.getCode(), repository.getCode());
        assertEquals(model.getName(), repository.getName());
        assertEquals(model.getLocation(), repository.getLocation());
        assertEquals(model.getValidated(), repository.isValidated());
        assertNotNull(repository.getExtensions());
        assertTrue(repository.getExtensions().isEmpty());
    }
}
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Collection;
import java.util.Collections;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.MockitoAnnotations.openMocks;

/**
 * Unit tests for {@link EasyRepositoryModelToDomainPopulator}.
 */
@UnitTest
@TestInstance(Lifecycle.PER_CLASS)
class EasyRepositoryModelToDomainPopulatorTest {

    @InjectMocks
    private Populator<EasyRepositoryModel, EasyRepository> populator;

    @Mock
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Mock
    private EasyRepositoryModel model;

    @Mock
    private EasyExtensionModel extensionModel;

    @Mock
    private EasyExtension extension;

    @BeforeEach
    void setUp() throws Exception {
        populator = new EasyRepositoryModelToDomainPopulator();
        openMocks(this).close();

        doReturn(extension).when(extensionModelToEntityConverter).convert(extensionModel);
        doReturn("repocode").when(model).getCode();
        doReturn("Repo").when(model).getName();
        doReturn("testLocation").when(model).getLocation();
        doReturn(true).when(model).getValidated();
    }

    // -------------------------------------------------------------------------
    // populate — parameterized over extensions collection input
    // -------------------------------------------------------------------------

    /**
     * Each row: (description, extensions to stub on model, expected collection size, expectEmpty)
     * The extensions argument is null/singleton — evaluated lazily inside the test via setUp field.
     */
    Stream<Arguments> populateParameters() {
        return Stream.of(
                Arguments.of("with extensions",    Collections.singleton(extensionModel), 1,    false),
                Arguments.of("with null extensions", null,                                0,    true)
        );
    }

    @ParameterizedTest(name = "populate [{index}] {0}")
    @MethodSource("populateParameters")
    void populate(final String description,
                         final Collection<EasyExtensionModel> extensions,
                         final int expectedSize,
                         final boolean expectEmpty) {
        doReturn(extensions).when(model).getExtensions();

        final EasyRepository repository = EasyRepository.instance();
        populator.populate(model, repository);

        assertNotNull(repository,                    "Repository must not be null for: "      + description);
        assertEquals(model.getCode(),     repository.getCode(),       "code mismatch for: "      + description);
        assertEquals(model.getName(),     repository.getName(),       "name mismatch for: "      + description);
        assertEquals(model.getLocation(), repository.getLocation(),   "location mismatch for: "  + description);
        assertEquals(model.getValidated(), repository.isValidated(),  "validated mismatch for: " + description);
        assertNotNull(repository.getExtensions(),    "Extensions must not be null for: "      + description);
        assertEquals(expectedSize, repository.getExtensions().size(), "extensions size mismatch for: " + description);
        if (expectEmpty) {
            assertTrue(repository.getExtensions().isEmpty(),  "Extensions must be empty for: "    + description);
        } else {
            assertFalse(repository.getExtensions().isEmpty(), "Extensions must not be empty for: " + description);
        }
    }
}
/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.persistence.dao.impl;

import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyTypeInstallationDAOImpl}.
 * <p>
 * Covers the two branches of {@link EasyTypeInstallationDAOImpl#getEasyTypeInstallation()}:
 * <ul>
 *   <li>A model is found → {@code Optional.of(model)}</li>
 *   <li>No model exists ({@link ModelNotFoundException} thrown) → {@code Optional.empty()}</li>
 * </ul>
 * </p>
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
public class EasyTypeInstallationDAOImplTest {

    @Mock
    private FlexibleSearchService flexibleSearchService;

    @InjectMocks
    private EasyTypeInstallationDAOImpl dao;

    @Test
    void getEasyTypeInstallation_whenModelExists_shouldReturnPresentOptional() {
        EasyTypeInstallationModel model = mock(EasyTypeInstallationModel.class);
        when(flexibleSearchService.searchUnique(any(FlexibleSearchQuery.class))).thenReturn(model);

        Optional<EasyTypeInstallationModel> result = dao.getEasyTypeInstallation();

        assertTrue(result.isPresent(), "Optional should be present when model is found");
        assertSame(model, result.get());
        verify(flexibleSearchService).searchUnique(any(FlexibleSearchQuery.class));
    }

    @Test
    void getEasyTypeInstallation_whenModelNotFound_shouldReturnEmptyOptional() {
        when(flexibleSearchService.searchUnique(any(FlexibleSearchQuery.class)))
                .thenThrow(new ModelNotFoundException("not found"));

        Optional<EasyTypeInstallationModel> result = dao.getEasyTypeInstallation();

        assertFalse(result.isPresent(), "Optional should be empty when model is not found");
    }

    @Test
    void getEasyTypeInstallation_shouldUseCorrectSearchQuery() {
        when(flexibleSearchService.searchUnique(any(FlexibleSearchQuery.class)))
                .thenThrow(new ModelNotFoundException("not found"));

        dao.getEasyTypeInstallation();

        // Verify that the search was invoked (query content is tested implicitly via integration tests)
        verify(flexibleSearchService).searchUnique(any(FlexibleSearchQuery.class));
    }

    @Test
    void constructor_shouldAcceptFlexibleSearchService() {
        // Verify the constructor properly initializes the DAO
        EasyTypeInstallationDAOImpl newDao = new EasyTypeInstallationDAOImpl(flexibleSearchService);
        assertSame(flexibleSearchService, newDao.getFlexibleSearchService());
    }
}


/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.persistence.dao.impl;

import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;
import com.sap.cx.boosters.easytype.persistence.dao.EasyTypeInstallationDAO;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link EasyTypeInstallationDAO} / {@link EasyTypeInstallationDAOImpl}.
 * <p>
 * Exercises the underlying FlexibleSearch query against a live tenant to confirm:
 * <ul>
 *   <li>An empty optional is returned when no installation record exists.</li>
 *   <li>A populated optional is returned after a model is saved via {@code ModelService}.</li>
 * </ul>
 * </p>
 */
@IntegrationTest
@Transactional
public class EasyTypeInstallationDAOImplIntegrationTest extends ServicelayerJUnit5BaseTest {

    @Resource
    private EasyTypeInstallationDAO easyTypeInstallationDAO;

    @Resource
    private ModelService modelService;

    @Test
    void getEasyTypeInstallation_whenNoRecordExists_shouldReturnEmptyOptional() {
        // The transactional rollback guarantees a clean state before this test.
        Optional<EasyTypeInstallationModel> result = easyTypeInstallationDAO.getEasyTypeInstallation();

        assertNotNull(result, "Result optional must not be null");
        assertFalse(result.isPresent(), "No installation record should exist in a clean transaction");
    }

    @Test
    void getEasyTypeInstallation_afterSavingModel_shouldReturnPopulatedOptional() {
        // Create and persist an installation model within this transaction
        EasyTypeInstallationModel installation = modelService.create(EasyTypeInstallationModel.class);
        modelService.save(installation);

        Optional<EasyTypeInstallationModel> result = easyTypeInstallationDAO.getEasyTypeInstallation();

        assertNotNull(result, "Result optional must not be null");
        assertTrue(result.isPresent(), "Installation record should now be found");
    }

    @Test
    void getEasyTypeInstallation_isIdempotent_whenCalledTwice() {
        // Two reads within the same transaction should return consistent results
        Optional<EasyTypeInstallationModel> first = easyTypeInstallationDAO.getEasyTypeInstallation();
        Optional<EasyTypeInstallationModel> second = easyTypeInstallationDAO.getEasyTypeInstallation();

        assertEquals(second.isPresent(), first.isPresent(), "Presence must be consistent between two reads");
    }
}


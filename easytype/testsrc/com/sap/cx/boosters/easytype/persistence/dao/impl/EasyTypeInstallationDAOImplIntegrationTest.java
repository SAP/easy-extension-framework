/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.persistence.dao.impl;

import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;
import com.sap.cx.boosters.easytype.persistence.dao.EasyTypeInstallationDAO;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.Optional;

import static org.junit.Assert.*;

/**
 * Integration tests for {@link EasyTypeInstallationDAO} / {@link EasyTypeInstallationDAOImpl}.
 * <p>
 * Exercises the underlying FlexibleSearch query against a live tenant to confirm:
 * <ul>
 *   <li>An empty optional is returned when no installation record exists.</li>
 *   <li>A populated optional is returned after a model is saved via {@code ModelService}.</li>
 * </ul>
 * The test extends {@link ServicelayerTransactionalTest} so that the transaction is automatically
 * rolled back after each test method, keeping the database clean.
 * </p>
 */
@IntegrationTest
public class EasyTypeInstallationDAOImplIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyTypeInstallationDAO easyTypeInstallationDAO;

    @Resource
    private ModelService modelService;

    @Test
    public void getEasyTypeInstallation_whenNoRecordExists_shouldReturnEmptyOptional() {
        // The transactional rollback guarantees a clean state before this test.
        Optional<EasyTypeInstallationModel> result = easyTypeInstallationDAO.getEasyTypeInstallation();

        assertNotNull("Result optional must not be null", result);
        assertFalse("No installation record should exist in a clean transaction", result.isPresent());
    }

    @Test
    public void getEasyTypeInstallation_afterSavingModel_shouldReturnPopulatedOptional() {
        // Create and persist an installation model within this transaction
        EasyTypeInstallationModel installation = modelService.create(EasyTypeInstallationModel.class);
        modelService.save(installation);

        Optional<EasyTypeInstallationModel> result = easyTypeInstallationDAO.getEasyTypeInstallation();

        assertNotNull("Result optional must not be null", result);
        assertTrue("Installation record should now be found", result.isPresent());
    }

    @Test
    public void getEasyTypeInstallation_isIdempotent_whenCalledTwice() {
        // Two reads within the same transaction should return consistent results
        Optional<EasyTypeInstallationModel> first  = easyTypeInstallationDAO.getEasyTypeInstallation();
        Optional<EasyTypeInstallationModel> second = easyTypeInstallationDAO.getEasyTypeInstallation();

        assertEquals("Presence must be consistent between two reads", first.isPresent(), second.isPresent());
    }
}


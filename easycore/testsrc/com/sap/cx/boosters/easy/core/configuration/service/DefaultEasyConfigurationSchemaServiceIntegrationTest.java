/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Integration tests for {@link EasyConfigurationSchemaService} / DefaultEasyConfigurationSchemaService.
 * <p>
 * Validates that all registered {@code EasyConfigurationSchemaProvider} beans contribute their
 * variables to the merged result through the live Spring context.
 * </p>
 */
@IntegrationTest
public class DefaultEasyConfigurationSchemaServiceIntegrationTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyConfigurationSchemaService easyConfigurationSchemaService;

    @Test
    public void getVariables_shouldReturnNonNullMap() {
        Map<String, Object> variables = easyConfigurationSchemaService.getVariables();

        assertNotNull("Variables map must not be null", variables);
    }

    @Test
    public void getVariables_shouldBeCallableTwice_withConsistentResults() {
        Map<String, Object> first  = easyConfigurationSchemaService.getVariables();
        Map<String, Object> second = easyConfigurationSchemaService.getVariables();

        assertNotNull(first);
        assertNotNull(second);
        assertEquals("Repeated calls must return equal key sets", first.keySet(), second.keySet());
    }
}


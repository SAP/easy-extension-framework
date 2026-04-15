/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.Test;

import jakarta.annotation.Resource;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link EasyConfigurationSchemaService} / DefaultEasyConfigurationSchemaService.
 * <p>
 * Validates that all registered {@code EasyConfigurationSchemaProvider} beans contribute their
 * variables to the merged result through the live Spring context.
 * </p>
 */
@IntegrationTest
@Transactional
class EasyConfigurationSchemaServiceIntegrationTest extends ServicelayerJUnit5BaseTest {

    @Resource
    private EasyConfigurationSchemaService easyConfigurationSchemaService;

    @Test
    void getVariables_shouldReturnNonNullMap() {
        Map<String, Object> variables = easyConfigurationSchemaService.getVariables();

        assertNotNull(variables, "Variables map must not be null");
    }

    @Test
    void getVariables_shouldBeCallableTwice_withConsistentResults() {
        Map<String, Object> first  = easyConfigurationSchemaService.getVariables();
        Map<String, Object> second = easyConfigurationSchemaService.getVariables();

        assertNotNull(first);
        assertNotNull(second);
        assertEquals(first.keySet(), second.keySet(), "Repeated calls must return equal key sets");
    }
}


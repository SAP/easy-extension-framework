/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.service.impl;

import com.sap.cx.boosters.easy.easybackoffice.service.EasyBackofficeService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link EasyBackofficeService} / {@link DefaultEasyBackofficeService}.
 * <p>
 * Validates that backoffice configuration records are correctly fetched from the live DB
 * (via {@code FlexibleSearchService}), merged by priority, and filtered by principal association.
 * </p>
 */
@IntegrationTest
@Transactional
@DisplayName("DefaultEasyBackofficeService Integration Tests")
class DefaultEasyBackofficeServiceIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP   = "/easybackoffice/test/service/easybackofficeservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easybackoffice/test/service/easybackofficeservice-integration-test-cleanup.impex";

    @Resource
    private EasyBackofficeService easyBackofficeService;

    @Resource
    private UserService userService;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
        // Make sure we're running as admin so no principal filter blocks the configs
        userService.setCurrentUser(userService.getAdminUser());
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // -----------------------------------------------------------------------
    // getConfiguration – basic read
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getConfiguration() should return a non-null map")
    void getConfiguration_shouldReturnNonNullMap() {
        final Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull(config, "Configuration map must not be null");
    }

    @Test
    @DisplayName("getConfiguration() should contain expected key and value from fixture data")
    void getConfiguration_withFixtureData_shouldContainExpectedKey() {
        final Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull(config);
        // Fixture inserts {"itBoCfgKey":"itBoCfgValue"} — must survive merge
        assertTrue(config.containsKey("itBoCfgKey"),
                "Configuration must contain key from fixture");
        assertEquals("itBoCfgValue", config.get("itBoCfgKey"));
    }

    // -----------------------------------------------------------------------
    // getConfiguration – priority-based merging
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getConfiguration() should let higher-priority config override lower-priority config")
    void getConfiguration_highPriorityOverridesLowPriority() {
        final Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull(config);
        // Fixture has two configs:
        //   priority 10 (low):  {"itSharedKey":"lowValue"}
        //   priority 20 (high): {"itSharedKey":"highValue"}
        // The higher-priority value must win.
        assertEquals("highValue", config.get("itSharedKey"),
                "Higher priority value must override lower priority");
    }

    // -----------------------------------------------------------------------
    // getConfiguration – empty configurations list
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getConfiguration() should return non-null map even when no configuration records exist")
    void getConfiguration_afterRemovingAllFixtures_shouldReturnEmptyOrNonNull() {
        // Even with no fixtures (clean DB) the method must not throw and must return non-null
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));

        final Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull(config, "Configuration map must not be null even when no records exist");
    }
}

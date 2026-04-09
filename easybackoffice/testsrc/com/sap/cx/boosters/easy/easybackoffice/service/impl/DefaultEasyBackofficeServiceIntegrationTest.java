/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.service.impl;

import com.sap.cx.boosters.easy.easybackoffice.service.EasyBackofficeService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Integration tests for {@link EasyBackofficeService} / {@link DefaultEasyBackofficeService}.
 * <p>
 * Validates that backoffice configuration records are correctly fetched from the live DB
 * (via {@code FlexibleSearchService}), merged by priority, and filtered by principal association.
 * </p>
 */
@IntegrationTest
public class DefaultEasyBackofficeServiceIntegrationTest extends ServicelayerTransactionalTest {

    private static final String IMPEX_SETUP   = "/easybackoffice/test/service/easybackofficeservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easybackoffice/test/service/easybackofficeservice-integration-test-cleanup.impex";

    @Resource
    private EasyBackofficeService easyBackofficeService;

    @Resource
    private UserService userService;

    @Before
    public void setUp() throws Exception {
        importCsv(IMPEX_SETUP, "utf-8");
        // Make sure we're running as admin so no principal filter blocks the configs
        userService.setCurrentUser(userService.getAdminUser());
    }

    @After
    public void tearDown() throws Exception {
        importCsv(IMPEX_CLEANUP, "utf-8");
    }

    // -----------------------------------------------------------------------
    // getConfiguration – basic read
    // -----------------------------------------------------------------------

    @Test
    public void getConfiguration_shouldReturnNonNullMap() {
        Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull("Configuration map must not be null", config);
    }

    @Test
    public void getConfiguration_withFixtureData_shouldContainExpectedKey() {
        Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull(config);
        // Fixture inserts {"itBoCfgKey":"itBoCfgValue"} — must survive merge
        assertTrue("Configuration must contain key from fixture",
                config.containsKey("itBoCfgKey"));
        assertEquals("itBoCfgValue", config.get("itBoCfgKey"));
    }

    // -----------------------------------------------------------------------
    // getConfiguration – priority-based merging
    // -----------------------------------------------------------------------

    @Test
    public void getConfiguration_highPriorityOverridesLowPriority() {
        Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull(config);
        // Fixture has two configs:
        //   priority 10 (low):  {"itSharedKey":"lowValue"}
        //   priority 20 (high): {"itSharedKey":"highValue"}
        // The higher-priority value must win.
        assertEquals("Higher priority value must override lower priority",
                "highValue", config.get("itSharedKey"));
    }

    // -----------------------------------------------------------------------
    // getConfiguration – empty configurations list
    // -----------------------------------------------------------------------

    @Test
    public void getConfiguration_afterRemovingAllFixtures_shouldReturnEmptyOrNonNull() throws Exception {
        // Even with no fixtures (clean DB) the method must not throw and must return non-null
        importCsv(IMPEX_CLEANUP, "utf-8");

        Map<String, Object> config = easyBackofficeService.getConfiguration();

        assertNotNull("Configuration map must not be null even when no records exist", config);
    }
}


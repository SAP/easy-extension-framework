/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Integration tests for {@link EasyConfigurationService} / DefaultEasyConfigurationService.
 * <p>
 * Validates JSON configuration merging, per-extension configuration extraction, and edge-case
 * handling (null / empty) through the live service-layer beans.
 * </p>
 */
@IntegrationTest
public class DefaultEasyConfigurationServiceIntegrationTest extends ServicelayerTransactionalTest {

    private static final String IMPEX_SETUP   = "/easycore/test/configuration/service/easyconfigurationservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/configuration/service/easyconfigurationservice-integration-test-cleanup.impex";

    private static final String REPO_CODE        = "it-cfg-svc-repo";
    private static final String EXT_WITH_CONFIG  = "it-cfg-ext-a";
    private static final String EXT_NO_CONFIG    = "it-cfg-ext-b";

    @Resource
    private EasyConfigurationService easyConfigurationService;

    @Resource
    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    @Before
    public void setUp() throws Exception {
        importCsv(IMPEX_SETUP, "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv(IMPEX_CLEANUP, "utf-8");
    }

    // -----------------------------------------------------------------------
    // getConfiguration  (merged across all installed extensions)
    // -----------------------------------------------------------------------

    @Test
    public void getConfiguration_shouldMergeAllInstalledExtensionConfigurations() {
        Map<String, Object> config = easyConfigurationService.getConfiguration();

        assertNotNull("Merged configuration must not be null", config);
        // The fixture sets {"cfgKey":"cfgValue"} on it-cfg-ext-a which is installed
        assertTrue("Merged config must contain key from installed extension", config.containsKey("cfgKey"));
        assertEquals("cfgValue", config.get("cfgKey"));
    }

    // -----------------------------------------------------------------------
    // getConfigurationForExtension
    // -----------------------------------------------------------------------

    @Test
    public void getConfigurationForExtension_withValidJsonConfig_shouldReturnParsedMap() {
        EasyExtensionModel extA = findExtension(EXT_WITH_CONFIG, REPO_CODE);
        assertNotNull(extA);

        Map<String, Object> config = easyConfigurationService.getConfigurationForExtension(extA);

        assertNotNull(config);
        assertFalse("Config map must not be empty for extension with JSON config", config.isEmpty());
        assertEquals("cfgValue", config.get("cfgKey"));
    }

    @Test
    public void getConfigurationForExtension_withNullConfiguration_shouldReturnEmptyMap() {
        EasyExtensionModel extB = findExtension(EXT_NO_CONFIG, REPO_CODE);
        assertNotNull(extB);
        assertNull("Fixture for extB must have null configuration", extB.getConfiguration());

        Map<String, Object> config = easyConfigurationService.getConfigurationForExtension(extB);

        assertNotNull(config);
        assertTrue("Config map must be empty for extension with null configuration", config.isEmpty());
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private EasyExtensionModel findExtension(String id, String repoCode) {
        return easyExtensionGenericDao.find().stream()
                .filter(e -> id.equals(e.getId())
                        && e.getRepository() != null
                        && repoCode.equals(e.getRepository().getCode()))
                .findFirst()
                .orElse(null);
    }
}


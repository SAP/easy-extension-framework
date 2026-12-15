/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.testframework.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.annotation.Resource;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link EasyConfigurationService} / DefaultEasyConfigurationService.
 * <p>
 * Validates JSON configuration merging, per-extension configuration extraction, and edge-case
 * handling (null / empty) through the live service-layer beans.
 * </p>
 */
@IntegrationTest
@Transactional
class EasyConfigurationServiceIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP   = "/easycore/test/configuration/service/easyconfigurationservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/configuration/service/easyconfigurationservice-integration-test-cleanup.impex";

    private static final String REPO_CODE        = "it-cfg-svc-repo";
    private static final String EXT_WITH_CONFIG  = "it-cfg-ext-a";
    private static final String EXT_NO_CONFIG    = "it-cfg-ext-b";

    @Resource
    private EasyConfigurationService easyConfigurationService;

    @Resource
    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    @Resource
    private ImportService importService;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    // -----------------------------------------------------------------------
    // getConfiguration  (merged across all installed extensions)
    // -----------------------------------------------------------------------

    @Test
    void getConfiguration_shouldMergeAllInstalledExtensionConfigurations() {
        Map<String, Object> config = easyConfigurationService.getConfiguration();

        assertNotNull(config, "Merged configuration must not be null");
        // The fixture sets {"cfgKey":"cfgValue"} on it-cfg-ext-a which is installed
        assertTrue(config.containsKey("cfgKey"), "Merged config must contain key from installed extension");
        assertEquals("cfgValue", config.get("cfgKey"));
    }

    // -----------------------------------------------------------------------
    // getConfigurationForExtension
    // -----------------------------------------------------------------------

    @Test
    void getConfigurationForExtension_withValidJsonConfig_shouldReturnParsedMap() {
        EasyExtensionModel extA = findExtension(EXT_WITH_CONFIG);
        assertNotNull(extA);

        Map<String, Object> config = easyConfigurationService.getConfigurationForExtension(extA);

        assertNotNull(config);
        assertFalse(config.isEmpty(), "Config map must not be empty for extension with JSON config");
        assertEquals("cfgValue", config.get("cfgKey"));
    }

    @Test
    void getConfigurationForExtension_withNullConfiguration_shouldReturnEmptyMap() {
        EasyExtensionModel extB = findExtension(EXT_NO_CONFIG);
        assertNotNull(extB);
        assertNull(extB.getConfiguration(), "Fixture for extB must have null configuration");

        Map<String, Object> config = easyConfigurationService.getConfigurationForExtension(extB);

        assertNotNull(config);
        assertTrue(config.isEmpty(), "Config map must be empty for extension with null configuration");
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private EasyExtensionModel findExtension(String id) {
        return easyExtensionGenericDao.find().stream()
                .filter(e -> id.equals(e.getId())
                        && e.getRepository() != null
                        && REPO_CODE.equals(e.getRepository().getCode()))
                .findFirst()
                .orElse(null);
    }
}

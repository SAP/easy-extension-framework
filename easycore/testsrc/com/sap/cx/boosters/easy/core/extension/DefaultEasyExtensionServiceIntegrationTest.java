/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Integration tests for {@link EasyExtensionService} / {@link com.sap.cx.boosters.easy.core.extension.impl.DefaultEasyExtensionService}.
 * <p>
 * Exercises DB-backed look-ups and configuration persistence through the live service-layer beans.
 * </p>
 */
@IntegrationTest
public class DefaultEasyExtensionServiceIntegrationTest extends ServicelayerTransactionalTest {

    private static final String IMPEX_SETUP   = "/easycore/test/extension/service/easyextensionservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/extension/service/easyextensionservice-integration-test-cleanup.impex";

    private static final String REPO_CODE    = "it-ext-svc-repo";
    private static final String EXTENSION_ID = "it-demo";

    @Resource
    private EasyExtensionService easyExtensionService;

    @Before
    public void setUp() throws Exception {
        importCsv(IMPEX_SETUP, "utf-8");
    }

    @After
    public void tearDown() throws Exception {
        importCsv(IMPEX_CLEANUP, "utf-8");
    }

    // -----------------------------------------------------------------------
    // getExtensionByRepositoryCodeAndExtensionId
    // -----------------------------------------------------------------------

    @Test
    public void getExtensionByRepositoryCodeAndExtensionId_shouldReturnDomainObject() {
        EasyExtension extension = easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);

        assertNotNull("Extension domain must not be null", extension);
        assertEquals(EXTENSION_ID, extension.getId());
    }

    @Test(expected = IllegalArgumentException.class)
    public void getExtensionByRepositoryCodeAndExtensionId_nullRepoCode_shouldThrow() {
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(null, EXTENSION_ID);
    }

    @Test(expected = IllegalArgumentException.class)
    public void getExtensionByRepositoryCodeAndExtensionId_nullExtensionId_shouldThrow() {
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(REPO_CODE, null);
    }

    @Test(expected = UnknownIdentifierException.class)
    public void getExtensionByRepositoryCodeAndExtensionId_unknownRepo_shouldThrow() {
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("non-existent-repo", EXTENSION_ID);
    }

    @Test(expected = UnknownIdentifierException.class)
    public void getExtensionByRepositoryCodeAndExtensionId_unknownExtension_shouldThrow() {
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(REPO_CODE, "non-existent-extension");
    }

    // -----------------------------------------------------------------------
    // getExtensionForRepositoryCodeAndExtensionId
    // -----------------------------------------------------------------------

    @Test
    public void getExtensionForRepositoryCodeAndExtensionId_shouldReturnModel() {
        EasyExtensionModel model = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);

        assertNotNull("Extension model must not be null", model);
        assertEquals(EXTENSION_ID, model.getId());
    }

    // -----------------------------------------------------------------------
    // getInstalledExtensions
    // -----------------------------------------------------------------------

    @Test
    public void getInstalledExtensions_shouldReturnInstalledOnly() {
        List<EasyExtensionModel> installed = easyExtensionService.getInstalledExtensions();

        assertNotNull(installed);
        // the fixture marks it-demo as installed=true, so at least one must appear
        assertFalse("At least one installed extension expected", installed.isEmpty());
        assertTrue(installed.stream().allMatch(e -> Boolean.TRUE.equals(e.getInstalled())));
    }

    // -----------------------------------------------------------------------
    // saveExtensionConfiguration
    // -----------------------------------------------------------------------

    @Test
    public void saveExtensionConfiguration_shouldPersistJsonConfiguration() throws EasyCoreException {
        EasyExtensionModel model = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);

        Map<String, Object> config = Map.of("key1", "value1", "key2", 42);
        easyExtensionService.saveExtensionConfiguration(model, config);

        // Re-read from DB
        EasyExtensionModel refreshed = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);
        assertNotNull("Configuration JSON must have been saved", refreshed.getConfiguration());
        assertTrue(refreshed.getConfiguration().contains("key1"));
        assertTrue(refreshed.getConfiguration().contains("value1"));
    }

    @Test
    public void saveExtensionConfiguration_withNullConfiguration_shouldNotChangeExisting() throws EasyCoreException {
        EasyExtensionModel model = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);
        String originalConfig = model.getConfiguration();

        easyExtensionService.saveExtensionConfiguration(model, null);

        EasyExtensionModel refreshed = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);
        assertEquals("Null config must not overwrite existing configuration", originalConfig, refreshed.getConfiguration());
    }
}


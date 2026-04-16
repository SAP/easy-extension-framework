/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link EasyExtensionService} /
 * {@link com.sap.cx.boosters.easy.core.extension.impl.DefaultEasyExtensionService}.
 * <p>
 * Exercises DB-backed look-ups and configuration persistence through the live service-layer beans.
 * </p>
 */
@IntegrationTest
@Transactional
@DisplayName("DefaultEasyExtensionService Integration Tests")
class DefaultEasyExtensionServiceIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP   = "/easycore/test/extension/service/easyextensionservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/extension/service/easyextensionservice-integration-test-cleanup.impex";

    private static final String REPO_CODE    = "it-ext-svc-repo";
    private static final String EXTENSION_ID = "it-demo";

    @Resource
    private EasyExtensionService easyExtensionService;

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
    // getExtensionByRepositoryCodeAndExtensionId — guard checks (parameterized)
    // -----------------------------------------------------------------------

    static Stream<Arguments> invalidLookupArgs() {
        return Stream.of(
                Arguments.of(null,             EXTENSION_ID,          IllegalArgumentException.class,  "null repoCode"),
                Arguments.of(REPO_CODE,        null,                  IllegalArgumentException.class,  "null extensionId"),
                Arguments.of("non-existent",   EXTENSION_ID,          UnknownIdentifierException.class, "unknown repoCode"),
                Arguments.of(REPO_CODE,        "non-existent-ext",    UnknownIdentifierException.class, "unknown extensionId")
        );
    }

    @ParameterizedTest(name = "getExtensionByRepositoryCodeAndExtensionId throws {2} for {3}")
    @MethodSource("invalidLookupArgs")
    @DisplayName("getExtensionByRepositoryCodeAndExtensionId throws expected exception for invalid inputs")
    void getExtensionByRepositoryCodeAndExtensionId_invalidArgs_shouldThrow(
            final String repoCode,
            final String extensionId,
            final Class<? extends Exception> expectedException,
            final String description) {

        assertThrows(expectedException,
                () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(repoCode, extensionId),
                "Expected " + expectedException.getSimpleName() + " for: " + description);
    }

    // -----------------------------------------------------------------------
    // getExtensionByRepositoryCodeAndExtensionId — happy path
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getExtensionByRepositoryCodeAndExtensionId returns a domain object with the correct id")
    void getExtensionByRepositoryCodeAndExtensionId_shouldReturnDomainObject() {
        final EasyExtension extension =
                easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);

        assertNotNull(extension, "Extension domain must not be null");
        assertEquals(EXTENSION_ID, extension.getId());
    }

    // -----------------------------------------------------------------------
    // getExtensionForRepositoryCodeAndExtensionId
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getExtensionForRepositoryCodeAndExtensionId returns a model with the correct id")
    void getExtensionForRepositoryCodeAndExtensionId_shouldReturnModel() {
        final EasyExtensionModel model =
                easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);

        assertNotNull(model, "Extension model must not be null");
        assertEquals(EXTENSION_ID, model.getId());
    }

    // -----------------------------------------------------------------------
    // getInstalledExtensions
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getInstalledExtensions returns only extensions with installed=true")
    void getInstalledExtensions_shouldReturnInstalledOnly() {
        final List<EasyExtensionModel> installed = easyExtensionService.getInstalledExtensions();

        assertNotNull(installed);
        assertFalse(installed.isEmpty(), "At least one installed extension expected (fixture marks it-demo as installed)");
        assertTrue(installed.stream().allMatch(e -> Boolean.TRUE.equals(e.getInstalled())),
                "All returned extensions must have installed=true");
    }

    // -----------------------------------------------------------------------
    // saveExtensionConfiguration
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("saveExtensionConfiguration persists the JSON configuration to the database")
    void saveExtensionConfiguration_shouldPersistJsonConfiguration() throws EasyCoreException {
        final EasyExtensionModel model =
                easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);

        final Map<String, Object> config = Map.of("key1", "value1", "key2", 42);
        easyExtensionService.saveExtensionConfiguration(model, config);

        // Re-read from DB
        final EasyExtensionModel refreshed =
                easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);
        assertNotNull(refreshed.getConfiguration(), "Configuration JSON must have been saved");
        assertTrue(refreshed.getConfiguration().contains("key1"),  "Saved config must contain key1");
        assertTrue(refreshed.getConfiguration().contains("value1"), "Saved config must contain value1");
    }

    @Test
    @DisplayName("saveExtensionConfiguration with null config does not overwrite the existing configuration")
    void saveExtensionConfiguration_withNullConfiguration_shouldNotChangeExisting() throws EasyCoreException {
        final EasyExtensionModel model =
                easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);
        final String originalConfig = model.getConfiguration();

        easyExtensionService.saveExtensionConfiguration(model, null);

        final EasyExtensionModel refreshed =
                easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPO_CODE, EXTENSION_ID);
        assertEquals(originalConfig, refreshed.getConfiguration(),
                "Null config must not overwrite existing configuration");
    }
}


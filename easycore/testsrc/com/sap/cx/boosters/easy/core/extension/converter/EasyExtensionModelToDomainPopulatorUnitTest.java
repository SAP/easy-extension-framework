/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.converter;

import java.util.List;
import org.apache.commons.configuration2.BaseConfiguration;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationSchemaService;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.catalog.model.CatalogUnawareMediaModel;
import de.hybris.platform.converters.Populator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyExtensionModelToDomainPopulator}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyExtensionModelToDomainPopulator Tests")
class EasyExtensionModelToDomainPopulatorUnitTest {

    @Mock
    private EasyEventService easyEventService;

    @Mock
    private EasyConfigurationSchemaService easyConfigurationSchemaService;

    // built manually so we can call the setter for easyEventService
    private Populator<EasyExtensionModel, EasyExtension> easyExtensionModelToDomainPopulator;

    private EasyExtensionModel model;

    @BeforeEach
    void setUp() {
        final EasyExtensionModelToDomainPopulator populator = new EasyExtensionModelToDomainPopulator();
        populator.setEasyEventService(easyEventService);
        populator.setEasyConfigurationSchemaService(easyConfigurationSchemaService);
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        doReturn(new BaseConfiguration()).when(configurationService).getConfiguration();
        populator.setConfigurationService(configurationService);
        easyExtensionModelToDomainPopulator = populator;

        model = mock(EasyExtensionModel.class);
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn("testExtension").when(model).getId();
        doReturn("Test Extension").when(model).getName();
        lenient().doReturn(Map.of(ExtensionVersionType.AVAILABLE, "4dg89hd", ExtensionVersionType.INSTALLED, "353kj6")).when(model).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.1",   ExtensionVersionType.INSTALLED, "0.0.1")).when(model).getVersion();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "0.1",     ExtensionVersionType.AVAILABLE, "0.2")).when(model).getEasyVersion();
        doReturn("Test Extension Description").when(model).getDescription();
        doReturn("Init.groovy").when(model).getInit();
        final CatalogUnawareMediaModel iconMedia = mock(CatalogUnawareMediaModel.class);
        lenient().doReturn("testIconPath").when(iconMedia).getURL();
        lenient().doReturn(iconMedia).when(model).getIcon();
        doReturn("src/main/groovy").when(model).getGroovyMainPath();
        doReturn("src/test/groovy").when(model).getGroovyTestPath();
        lenient().doReturn(repository).when(model).getRepository();
        lenient().doReturn("test-repository").when(repository).getCode();
    }

    // =========================================================================
    // Parameterized test arguments: (description, latestEvent or null)
    // =========================================================================

    static Stream<Arguments> latestEventScenarios() {
        final EasyEventModel eventWithSuccess = mock(EasyEventModel.class);
        doReturn(EasyEventStatusType.SUCCESS).when(eventWithSuccess).getStatus();

        return Stream.of(
                Arguments.of("no latest event (null)",    null),
                Arguments.of("latest event with SUCCESS", eventWithSuccess)
        );
    }

    // =========================================================================
    // populate() — parameterized across event presence
    // =========================================================================

    @ParameterizedTest(name = "populate() correctly maps all fields — {0}")
    @MethodSource("latestEventScenarios")
    @DisplayName("populate() maps all model fields to the domain object regardless of latest event presence")
    void populate_mapsAllFields(final String description, final EasyEventModel latestEvent) {
        // Arrange event-service stubs
        doReturn(latestEvent).when(easyEventService).getLatestEvent(anyString(), anyString());
        if (latestEvent != null) {
            doReturn(100).when(easyEventService).getCompletionProgress(latestEvent);
        }

        final EasyExtension extension = EasyExtension.instance();

        // Act
        easyExtensionModelToDomainPopulator.populate(model, extension);

        // Assert — common fields always populated
        assertNotNull(extension);
        assertEquals(model.getId(),          extension.getId(),            "id mismatch");
        assertEquals(model.getName(),        extension.getName(),          "name mismatch");
        assertEquals(
                model.getVersion().get(ExtensionVersionType.AVAILABLE),
                getValue(extension.getVersion(), EasyCoreConstants.AVAILABLE),
                "available version mismatch");
        assertEquals(
                model.getVersion().get(ExtensionVersionType.INSTALLED),
                getValue(extension.getVersion(), EasyCoreConstants.INSTALLED),
                "installed version mismatch");
        assertEquals(model.getDescription(),    extension.getDescription(),    "description mismatch");
        assertEquals(model.getInit(),           extension.getInit(),           "init mismatch");
        assertEquals(model.getIcon().getURL(), extension.getThumbnail(),      "thumbnail mismatch");
        assertEquals(model.getGroovyMainPath(), extension.getGroovyMainPath(), "groovyMainPath mismatch");
        assertEquals(model.getGroovyTestPath(), extension.getGroovyTestPath(), "groovyTestPath mismatch");

        // Assert — event-related fields
        verify(easyEventService, times(1)).getLatestEvent(anyString(), anyString());
        if (latestEvent != null) {
            assertEquals(EasyEventStatusType.SUCCESS.getCode(), extension.getLastEventStatus(),
                    "lastEventStatus must reflect the latest event status");
            assertEquals(100, extension.getProgressPercentage(),
                    "progressPercentage must equal getCompletionProgress() result");
            verify(easyEventService, times(1)).getCompletionProgress(latestEvent);
        } else {
            verify(easyEventService, never()).getCompletionProgress(any());
        }
    }

    // =========================================================================
    // Helper
    // =========================================================================

    @Test
    @DisplayName("populate() uses default icon path when icon media is null")
    void populate_usesDefaultIconWhenIconIsNull() {
        doReturn(null).when(model).getIcon();
        doReturn(null).when(easyEventService).getLatestEvent(anyString(), anyString());

        final EasyExtension extension = EasyExtension.instance();
        easyExtensionModelToDomainPopulator.populate(model, extension);

        assertEquals(EasyCoreConstants.DEFAULT_EXTENSION_ICON, extension.getThumbnail(), "thumbnail must fall back to default icon");
    }

    // =========================================================================
    // Configuration schema
    // =========================================================================

    @Test
    @DisplayName("populate() sets the schema with the values of the placeholders")
    void populate_setsResolvedSchema() throws Exception {
        final Map<String, Object> schema = Map.of("enum", List.of("electronics"));
        doReturn("{}").when(model).getConfigurationSchema();
        doReturn(schema).when(easyConfigurationSchemaService).getResolvedSchema(model);

        final EasyExtension extension = EasyExtension.instance();
        easyExtensionModelToDomainPopulator.populate(model, extension);

        assertEquals(schema, extension.getConfigurationSchema());
    }

    @Test
    @DisplayName("populate() goes on if the schema cannot be prepared, so the list of extensions still works")
    void populate_continuesWithBrokenSchema() throws Exception {
        doReturn("{}").when(model).getConfigurationSchema();
        doThrow(new IllegalStateException("broken")).when(easyConfigurationSchemaService).getResolvedSchema(model);

        final EasyExtension extension = EasyExtension.instance();
        assertDoesNotThrow(() -> easyExtensionModelToDomainPopulator.populate(model, extension));

        assertEquals("testExtension", extension.getId());
        assertNull(extension.getConfigurationSchema());
    }

    // =========================================================================
    // Helper
    // =========================================================================

    private String getValue(final Object object, final String key) {
        return switch (object) {
            case String value -> value;
            case Map<?, ?> map when map.containsKey(key) -> map.get(key).toString();
            case null, default -> null;
        };
    }

    @Test
    void requiredForStartup_isPopulated() {
        doReturn(true).when(model).getRequiredForStartup();
        final EasyExtension extension = new EasyExtension();

        easyExtensionModelToDomainPopulator.populate(model, extension);

        assertTrue(extension.isRequiredForStartup());
    }

    @ParameterizedTest
    @CsvSource({"false,,2,false,true", "true,1,2,false,true", "true,2,2,false,false", "true,1,2,true,false", "false,,2,true,false"})
    void installationNeeded_isPopulated(final boolean installed, final String installedRevision, final String availableRevision, final boolean orphaned, final boolean expected) {
        final Map<ExtensionVersionType, String> revision = new HashMap<>();
        revision.put(ExtensionVersionType.AVAILABLE, availableRevision);
        if (null != installedRevision) {
            revision.put(ExtensionVersionType.INSTALLED, installedRevision);
        }
        doReturn(revision).when(model).getRevision();
        doReturn(installed).when(model).getInstalled();
        doReturn(orphaned).when(model).getOrphaned();
        final EasyExtension extension = new EasyExtension();

        easyExtensionModelToDomainPopulator.populate(model, extension);

        assertEquals(expected, extension.isInstallationNeeded());
    }

    @DisplayName("An extension of a system repository shows the release that it was installed from")
    @ParameterizedTest(name = "installed release {0}, revision {1}, repository has release {2} and revision r2: shows {3}")
    @CsvSource({
            "v1, r1, v2, v1",
            "v2, r2, v2, v2",
            // Installed before the release was stored
            ", r2, v2, v2",
            ", r1, v2, r1",
            // Not installed
            ", , v2, ",
            // The repository follows a branch
            ", r1, , r1"})
    void releaseOfSystemRepository(final String installedRelease, final String installedRevision, final String repositoryRelease, final String expected) {
        final EasySystemGitRepositoryModel repository = mock(EasySystemGitRepositoryModel.class);
        lenient().doReturn(repositoryRelease).when(repository).getRelease();
        doReturn(repository).when(model).getRepository();
        lenient().doReturn(versions(installedRevision, "r2")).when(model).getRevision();
        doReturn(versions(installedRelease, repositoryRelease)).when(model).getRelease();
        final EasyExtension extension = new EasyExtension();

        easyExtensionModelToDomainPopulator.populate(model, extension);

        final Map<?, ?> revision = (Map<?, ?>) extension.getRevision();
        assertEquals(expected, revision.get("installed"));
        assertEquals(null == repositoryRelease ? "r2" : repositoryRelease, revision.get("available"));
    }

    private static Map<ExtensionVersionType, String> versions(final String installed, final String available) {
        final Map<ExtensionVersionType, String> versions = new HashMap<>();
        if (null != installed) {
            versions.put(ExtensionVersionType.INSTALLED, installed);
        }
        if (null != available) {
            versions.put(ExtensionVersionType.AVAILABLE, available);
        }
        return versions;
    }
}

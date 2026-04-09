/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import com.sap.cx.boosters.easy.core.configuration.service.impl.DefaultEasyConfigurationService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@UnitTest
class DefaultEasyConfigurationServiceTest {

    @InjectMocks
    private DefaultEasyConfigurationService configurationService;

    @Mock
    private EasyExtensionService easyExtensionService;

    @BeforeEach
    void setUp() throws Exception {
        configurationService = new DefaultEasyConfigurationService();
        MockitoAnnotations.openMocks(this).close();
    }

    // ── getConfigurationForExtension ──────────────────────────────────────

    @Test
    void getConfigurationForExtension_nullConfig_returnsEmptyMap() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getConfiguration()).thenReturn(null);

        Map<String, Object> result = configurationService.getConfigurationForExtension(extension);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @ParameterizedTest(name = "invalid JSON [{0}] returns empty map")
    @ValueSource(strings = {"not-json", "{bad", "[]"})
    void getConfigurationForExtension_invalidJson_returnsEmptyMap(String invalidJson) {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getConfiguration()).thenReturn(invalidJson);

        Map<String, Object> result = configurationService.getConfigurationForExtension(extension);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getConfigurationForExtension_validJson_returnsParsedMap() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getConfiguration()).thenReturn("{\"color\":\"blue\",\"size\":42}");

        Map<String, Object> result = configurationService.getConfigurationForExtension(extension);

        assertEquals("blue", result.get("color"));
        assertEquals(42, result.get("size"));
    }

    @Test
    void getConfigurationForExtension_emptyJsonObject_returnsEmptyMap() {
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getConfiguration()).thenReturn("{}");

        Map<String, Object> result = configurationService.getConfigurationForExtension(extension);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // ── getConfiguration ─────────────────────────────────────────────────

    @Test
    void getConfiguration_noInstalledExtensions_returnsEmptyMap() {
        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of());

        Map<String, Object> result = configurationService.getConfiguration();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getConfiguration_singleExtensionWithConfig_returnsMergedMap() {
        EasyExtensionModel ext = mock(EasyExtensionModel.class);
        when(ext.getConfiguration()).thenReturn("{\"key\":\"value\"}");
        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of(ext));

        Map<String, Object> result = configurationService.getConfiguration();

        assertEquals("value", result.get("key"));
    }

    @Test
    void getConfiguration_multipleExtensions_mergesAllConfigs() {
        EasyExtensionModel ext1 = mock(EasyExtensionModel.class);
        when(ext1.getConfiguration()).thenReturn("{\"k1\":\"v1\"}");

        EasyExtensionModel ext2 = mock(EasyExtensionModel.class);
        when(ext2.getConfiguration()).thenReturn("{\"k2\":\"v2\"}");

        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of(ext1, ext2));

        Map<String, Object> result = configurationService.getConfiguration();

        assertEquals("v1", result.get("k1"));
        assertEquals("v2", result.get("k2"));
    }

    @ParameterizedTest(name = "extension with [{0}] config is skipped during merge")
    @NullAndEmptySource
    void getConfiguration_extensionWithNullOrEmptyConfig_isSkipped(String config) {
        EasyExtensionModel extBlank = mock(EasyExtensionModel.class);
        when(extBlank.getConfiguration()).thenReturn(config);

        EasyExtensionModel extValid = mock(EasyExtensionModel.class);
        when(extValid.getConfiguration()).thenReturn("{\"present\":true}");

        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of(extBlank, extValid));

        Map<String, Object> result = configurationService.getConfiguration();

        assertEquals(1, result.size());
        assertEquals(true, result.get("present"));
    }

    @Test
    void getConfiguration_laterExtensionOverridesEarlierKey() {
        EasyExtensionModel ext1 = mock(EasyExtensionModel.class);
        when(ext1.getConfiguration()).thenReturn("{\"shared\":\"first\"}");

        EasyExtensionModel ext2 = mock(EasyExtensionModel.class);
        when(ext2.getConfiguration()).thenReturn("{\"shared\":\"second\"}");

        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of(ext1, ext2));

        Map<String, Object> result = configurationService.getConfiguration();

        assertEquals("second", result.get("shared"));
    }
}


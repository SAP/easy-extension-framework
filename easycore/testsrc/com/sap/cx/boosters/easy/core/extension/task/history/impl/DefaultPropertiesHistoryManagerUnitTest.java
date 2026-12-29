/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.task.history.impl;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.configuration2.BaseConfiguration;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UnitTest
class DefaultPropertiesHistoryManagerUnitTest {

    private static final String KEY = "a.property";

    private final DefaultPropertiesHistoryManager manager = new DefaultPropertiesHistoryManager();
    private final Configuration configuration = new BaseConfiguration();
    private final EasyExtensionModel extension = mock(EasyExtensionModel.class);

    @BeforeEach
    void setUp() {
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        manager.setConfigurationService(configurationService);
        // The history is static, so each test has its own extension
        when(extension.getId()).thenReturn(UUID.randomUUID().toString());
    }

    @Test
    void theValueIsBackAfterASecondInstallation() {
        configuration.setProperty(KEY, "shop");
        install("first");
        install("first");
        install("second");
        manager.restoreFromHistory(extension, KEY);
        assertEquals("shop", configuration.getProperty(KEY));
    }

    @Test
    void aNewPropertyIsGoneAfterwards() {
        install("first");
        install("second");
        manager.restoreFromHistory(extension, KEY);
        assertFalse(configuration.containsKey(KEY));
    }

    @Test
    void aValueThatWasChangedAfterTheInstallationStays() {
        configuration.setProperty(KEY, "shop");
        install("first");
        configuration.setProperty(KEY, "operator");
        manager.restoreFromHistory(extension, KEY);
        assertEquals("operator", configuration.getProperty(KEY));
    }

    @Test
    void aValueThatWasChangedBetweenTwoInstallationsIsBack() {
        configuration.setProperty(KEY, "shop");
        install("first");
        configuration.setProperty(KEY, "operator");
        install("second");
        manager.restoreFromHistory(extension, KEY);
        assertEquals("operator", configuration.getProperty(KEY));
    }

    @Test
    void aPropertyThatAlreadyHadTheValueStays() {
        configuration.setProperty(KEY, "same");
        install("same");
        manager.restoreFromHistory(extension, KEY);
        assertEquals("same", configuration.getProperty(KEY));
    }

    private void install(final String value) {
        manager.logToHistory(extension, KEY, value);
        configuration.setProperty(KEY, value);
    }
}

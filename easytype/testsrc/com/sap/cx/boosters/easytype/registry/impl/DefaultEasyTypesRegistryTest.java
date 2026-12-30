/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.registry.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.converter.ConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.ModelConverter;
import org.apache.commons.configuration2.BaseConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class DefaultEasyTypesRegistryTest {

    private static final String ENUMERATION = "RefundReason";

    private final ConverterRegistry converterRegistry = mock(ConverterRegistry.class);
    private final DefaultEasyTypesRegistry registry = new DefaultEasyTypesRegistry();

    @BeforeEach
    void setUp() {
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        when(configurationService.getConfiguration()).thenReturn(new BaseConfiguration());
        registry.setConfigurationService(configurationService);
        registry.setConverterRegistry(converterRegistry);
    }

    @Test
    void anEnumerationOfSapCommerceKeepsItsClass() {
        when(converterRegistry.hasModelConverterForSourceType(ENUMERATION)).thenReturn(true);
        when(converterRegistry.getModelConverterBySourceType(ENUMERATION)).thenReturn(mock(ModelConverter.class));

        registry.registerEasyType(ENUMERATION);

        verify(converterRegistry, never()).removeModelConverterBySourceType(any());
        assertFalse(registry.getEasyTypes().containsKey(ENUMERATION));
    }

    @Test
    void aNewEnumerationWithoutAClassIsRefusedWithTheNameOfTheProperty() {
        final IllegalStateException exception = assertThrows(IllegalStateException.class, () -> registry.registerEasyType(ENUMERATION));

        assertTrue(exception.getMessage().contains("easytype.RefundReason.modelClass"));
    }
}

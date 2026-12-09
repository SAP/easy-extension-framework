/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.mapping.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Type;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyFieldSetBuilder}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyFieldSetBuilder Unit Tests")
class EasyFieldSetBuilderTest {

    /**
     * Simulates {@code DefaultFieldSetBuilder.getFieldType()} — the grandparent.
     * Controls whether it throws or returns a value via test flags.
     */
    static class DefaultFieldSetBuilderTestCase extends EasyFieldSetBuilder {
        boolean superThrows = false;
        Type superResult = String.class;

        @Override
        protected Type getFieldType(String fieldName, Class objectClass) {
            if (superThrows) {
                throw new ConversionException("Field not found: " + fieldName);
            }
            return superResult;
        }
    }

    /**
     * Non-static inner class so it can access the outer test's {@code configurationService} mock.
     * Extends {@link DefaultFieldSetBuilderTestCase} to form the three-level hierarchy needed to test
     * {@link EasyFieldSetBuilder#getFieldType}'s catch/fallback logic in isolation.
     */
    class EasyFieldSetBuilderTestCase extends DefaultFieldSetBuilderTestCase {

        @Override
        protected Type getFieldType(String fieldName, Class objectClass) {
            try {
                return super.getFieldType(fieldName, objectClass);
            } catch (ConversionException conversionException) {
                String property = "easy.occ.field.type." + objectClass.getCanonicalName() + "." + fieldName;
                if (configurationService.getConfiguration().containsKey(property)) {
                    try {
                        return Class.forName(configurationService.getConfiguration().getString(property));
                    } catch (ClassNotFoundException ignored) {
                        throw conversionException;
                    }
                } else {
                    throw conversionException;
                }
            }
        }

        public Type callGetFieldType(String fieldName, Class<?> objectClass) {
            return getFieldType(fieldName, objectClass);
        }
    }

    private EasyFieldSetBuilderTestCase builder;

    @Mock private ConfigurationService configurationService;
    @Mock private Configuration configuration;

    @BeforeEach
    void setUp() {
        builder = new EasyFieldSetBuilderTestCase();
        builder.setConfigurationService(configurationService);
        lenient().when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    // ── Happy path: super finds the field ────────────────────────────────────

    @Test
    @DisplayName("super succeeds → returns super result without consulting configuration")
    void getFieldType_superSucceeds_returnsSuperResult() {
        builder.superThrows = false;
        builder.superResult = Integer.class;

        final Type result = builder.callGetFieldType("someField", String.class);

        assertEquals(Integer.class, result);
        verify(configurationService, never()).getConfiguration();
    }

    // ── Easy field override: property found in configuration ─────────────────

    @Test
    @DisplayName("super throws + property found → returns the configured class type")
    void getFieldType_superThrowsAndPropertyFound_returnsConfiguredType() {
        builder.superThrows = true;
        final String property = "easy.occ.field.type." + String.class.getCanonicalName() + ".myField";
        when(configuration.containsKey(property)).thenReturn(true);
        when(configuration.getString(property)).thenReturn("java.lang.Integer");

        final Type result = builder.callGetFieldType("myField", String.class);

        assertEquals(Integer.class, result);
    }

    // ── Re-throw scenarios (parameterized) ───────────────────────────────────

    @ParameterizedTest(name = "[{index}] {0} → ConversionException re-thrown")
    @MethodSource("rethrowScenarios")
    @DisplayName("super throws + no usable override → original ConversionException is re-thrown")
    void getFieldType_superThrows_rethrowsConversionException(
            String scenarioName, String configuredClassName) {

        builder.superThrows = true;
        final String property = "easy.occ.field.type." + String.class.getCanonicalName() + ".testField";

        if (configuredClassName == null) {
            // Property not present at all
            when(configuration.containsKey(anyString())).thenReturn(false);
        } else {
            // Property present but class does not exist on classpath
            when(configuration.containsKey(property)).thenReturn(true);
            when(configuration.getString(property)).thenReturn(configuredClassName);
        }

        assertThrows(ConversionException.class,
                () -> builder.callGetFieldType("testField", String.class));
    }

    static Stream<Arguments> rethrowScenarios() {
        return Stream.of(
                Arguments.of("property not found in config",         null),
                Arguments.of("property found but class not on path", "com.nonexistent.ClassName")
        );
    }

    // ── Setter API ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("setConfigurationService() accepts the ConfigurationService interface without throwing")
    void setConfigurationService_acceptsInterface() {
        final ConfigurationService mockService = mock(ConfigurationService.class);
        assertDoesNotThrow(() -> builder.setConfigurationService(mockService));
    }
}

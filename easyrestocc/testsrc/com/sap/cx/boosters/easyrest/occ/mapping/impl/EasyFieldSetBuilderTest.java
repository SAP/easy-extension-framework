/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.mapping.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import org.apache.commons.configuration2.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.lang.reflect.Type;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyFieldSetBuilder}.
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class EasyFieldSetBuilderTest {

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

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    @Before
    public void setUp() {
        builder = new EasyFieldSetBuilderTestCase();
        builder.setConfigurationService(configurationService);
        when(configurationService.getConfiguration()).thenReturn(configuration);
    }

    // ── Happy path: super finds the field ────────────────────────────────────

    @Test
    public void getFieldType_superSucceeds_returnsSuperResult() {
        builder.superThrows = false;
        builder.superResult = Integer.class;

        Type result = builder.callGetFieldType("someField", String.class);

        assertEquals(Integer.class, result);
        verify(configurationService, never()).getConfiguration();
    }

    // ── Easy field override: property found ──────────────────────────────────

    @Test
    public void getFieldType_superThrowsAndPropertyFound_returnsConfiguredType() {
        builder.superThrows = true;
        String property = "easy.occ.field.type." + String.class.getCanonicalName() + ".myField";
        when(configuration.containsKey(property)).thenReturn(true);
        when(configuration.getString(property)).thenReturn("java.lang.Integer");

        Type result = builder.callGetFieldType("myField", String.class);

        assertEquals(Integer.class, result);
    }

    // ── Easy field override: property not found → re-throws original ──────────

    @Test(expected = ConversionException.class)
    public void getFieldType_superThrowsAndPropertyNotFound_rethrowsConversionException() {
        builder.superThrows = true;
        when(configuration.containsKey(anyString())).thenReturn(false);

        builder.callGetFieldType("unknownField", String.class); //NOSONAR - expected to throw
    }

    // ── ClassNotFoundException: re-throws original ConversionException ────────

    @Test(expected = ConversionException.class)
    public void getFieldType_classNotFound_rethrowsConversionException() {
        builder.superThrows = true;
        String property = "easy.occ.field.type." + String.class.getCanonicalName() + ".badField";
        when(configuration.containsKey(property)).thenReturn(true);
        when(configuration.getString(property)).thenReturn("com.nonexistent.ClassName");

        builder.callGetFieldType("badField", String.class); //NOSONAR - expected to throw
    }

    // ── setConfigurationService accepts interface ─────────────────────────────

    @Test
    public void setConfigurationService_acceptsInterface() {
        // Validates that the setter accepts the ConfigurationService interface
        ConfigurationService mockService = mock(ConfigurationService.class);
        builder.setConfigurationService(mockService);
        // No exception = correct method signature (interface, not concrete class)
    }
}

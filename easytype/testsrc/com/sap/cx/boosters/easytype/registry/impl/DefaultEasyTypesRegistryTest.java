/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.registry.impl;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.directpersistence.selfhealing.SelfHealingService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.i18n.I18NService;
import de.hybris.platform.servicelayer.internal.converter.ConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.ModelConverter;
import de.hybris.platform.servicelayer.internal.converter.impl.DefaultModelConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.impl.ItemModelConverter;
import de.hybris.platform.servicelayer.internal.model.impl.SourceTransformer;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.model.strategies.SerializationStrategy;
import de.hybris.platform.servicelayer.type.TypeService;
import groovy.lang.GroovyClassLoader;
import org.apache.commons.configuration2.BaseConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
        // The converter of a model class does not accept missing services
        registry.setModelService(mock(ModelService.class));
        registry.setI18nService(mock(I18NService.class));
        registry.setCommonI18NService(mock(CommonI18NService.class));
        registry.setSerializationStrategy(mock(SerializationStrategy.class));
        registry.setSourceTransformer(mock(SourceTransformer.class));
        registry.setSelfHealingService(mock(SelfHealingService.class));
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

    @Test
    void modelsOfATypeAndItsSubTypesReadTheirAttributesAgain() {
        final ComposedTypeModel cart = type("Cart");
        final ComposedTypeModel order = type("AbstractOrder");
        final ComposedTypeModel withoutConverter = type("WithoutConverter");
        when(order.getAllSubTypes()).thenReturn(List.of(cart, withoutConverter));
        final TypeService typeService = mock(TypeService.class);
        when(typeService.getComposedTypeForCode("AbstractOrder")).thenReturn(order);
        when(typeService.getComposedTypeForCode("Unknown")).thenThrow(new UnknownIdentifierException("Unknown"));
        registry.setTypeService(typeService);
        final ItemModelConverter orderConverter = converter("AbstractOrder");
        final ItemModelConverter cartConverter = converter("Cart");

        registry.refreshAttributes("AbstractOrder");
        registry.refreshAttributes("Unknown");

        verify(orderConverter).typeSystemChanged();
        verify(cartConverter).typeSystemChanged();
    }

    private static ComposedTypeModel type(final String code) {
        final ComposedTypeModel type = mock(ComposedTypeModel.class);
        when(type.getCode()).thenReturn(code);
        return type;
    }

    private ItemModelConverter converter(final String type) {
        final ItemModelConverter converter = mock(ItemModelConverter.class);
        when(converterRegistry.hasModelConverterForSourceType(type)).thenReturn(true);
        when(converterRegistry.getModelConverterBySourceType(type)).thenReturn(converter);
        return converter;
    }

    @Test
    void oldModelClassesAreForgottenExceptThePreviousOne() throws Exception {
        final DefaultModelConverterRegistry converters = new DefaultModelConverterRegistry() {
            @Override
            protected boolean isValidTypeCode(final String type) {
                return true;
            }

            @Override
            protected ModelConverter createDefaultConverter(final String type, final Class modelClass) {
                return mock(ModelConverter.class);
            }
        };
        registry.setConverterRegistry(converters);
        final Class<? extends ItemModel> other = newModelClass("OtherModel");
        registry.registerEasyType("Other", other);

        final List<Class<?>> versions = new ArrayList<>();
        for (int version = 0; version < 4; version++) {
            final Class<? extends ItemModel> modelClass = newModelClass("DemoModel");
            versions.add(modelClass);
            registry.registerEasyType("Demo", modelClass);
        }

        final Map<?, ?> known = (Map<?, ?>) ReflectionTestUtils.getField(converters, DefaultModelConverterRegistry.class, "modelToConverterMap");
        assertEquals(Set.of(other, versions.get(2), versions.get(3)), known.keySet());
        assertNotNull(ReflectionTestUtils.getField(converters, DefaultModelConverterRegistry.class, "modelToConverterCache"));
    }

    private static Class<? extends ItemModel> newModelClass(final String name) throws Exception {
        try (GroovyClassLoader classLoader = new GroovyClassLoader()) {
            return classLoader.parseClass("class " + name + " extends de.hybris.platform.core.model.ItemModel { }").asSubclass(ItemModel.class);
        }
    }
}

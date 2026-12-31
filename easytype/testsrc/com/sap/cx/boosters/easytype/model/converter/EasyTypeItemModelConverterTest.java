/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.model.converter;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.c2l.LanguageModel;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.user.TitleModel;
import de.hybris.platform.directpersistence.selfhealing.SelfHealingService;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.i18n.I18NService;
import de.hybris.platform.servicelayer.internal.model.impl.SourceTransformer;
import de.hybris.platform.servicelayer.model.ItemModelInternalContext;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.model.strategies.SerializationStrategy;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class EasyTypeItemModelConverterTest {

    private static final String QUALIFIER = "easyLabel";

    private final TypeService typeService = mock(TypeService.class);
    private final CommonI18NService commonI18NService = mock(CommonI18NService.class);
    private final AttributeDescriptorModel descriptor = mock(AttributeDescriptorModel.class);
    private final ItemModelInternalContext context = mock(ItemModelInternalContext.class);
    private final TitleModel title = new TitleModel(context);
    private final EasyTypeItemModelConverter converter = new EasyTypeItemModelConverter(mock(ModelService.class), mock(I18NService.class),
            commonI18NService, "Title", TitleModel.class, mock(SerializationStrategy.class), mock(SourceTransformer.class),
            mock(SelfHealingService.class), typeService);

    @BeforeEach
    void setUp() {
        when(context.getItemType()).thenReturn("Title");
        when(typeService.getAttributeDescriptor("Title", QUALIFIER)).thenReturn(descriptor);
        when(descriptor.getExtensionName()).thenReturn(EasytypeConstants.EXTENSIONNAME);
        when(descriptor.getQualifier()).thenReturn(QUALIFIER);
        when(descriptor.getLocalized()).thenReturn(false);
        when(descriptor.getAttributeHandler()).thenReturn("easyLabelHandler");
    }

    @Test
    void aPersistentAttributeUsesItsColumn() {
        when(descriptor.getAttributeHandler()).thenReturn(null);
        when(context.getPropertyValue(QUALIFIER)).thenReturn("stored");

        assertEquals("stored", converter.getAttributeValue(title, QUALIFIER));
        converter.setAttributeValue(title, QUALIFIER, "text");

        verify(context).setPropertyValue(QUALIFIER, "text");
        verify(context, never()).setDynamicValue(any(), any(), any());
    }

    @Test
    void aDynamicAttributeUsesItsHandler() {
        when(context.getDynamicValue(title, QUALIFIER)).thenReturn("computed");

        assertEquals("computed", converter.getAttributeValue(title, QUALIFIER));
        converter.setAttributeValue(title, QUALIFIER, "text");

        verify(context).setDynamicValue(title, QUALIFIER, "text");
        verify(context, never()).setPropertyValue(any(), any());
    }

    @Test
    void aLocalizedDynamicAttributeUsesItsHandlerForEachLanguage() {
        when(descriptor.getLocalized()).thenReturn(true);
        when(context.getLocalizedDynamicValue(title, QUALIFIER, null)).thenReturn("computed");
        when(context.getLocalizedDynamicValue(title, QUALIFIER, Locale.GERMAN)).thenReturn("berechnet");
        final LanguageModel french = mock(LanguageModel.class);
        when(commonI18NService.getLocaleForLanguage(french)).thenReturn(Locale.FRENCH);

        assertEquals("computed", converter.getAttributeValue(title, QUALIFIER));
        assertEquals("berechnet", converter.getLocalizedAttributeValue(title, QUALIFIER, Locale.GERMAN));
        converter.setAttributeValue(title, QUALIFIER, "current");
        converter.setAttributeValue(title, QUALIFIER, Map.of(Locale.GERMAN, "deutsch", french, "francais"));

        verify(context).setLocalizedDynamicValue(title, QUALIFIER, null, "current");
        verify(context).setLocalizedDynamicValue(title, QUALIFIER, Locale.GERMAN, "deutsch");
        verify(context).setLocalizedDynamicValue(title, QUALIFIER, Locale.FRENCH, "francais");
        verify(context, never()).setLocalizedValue(any(), any(), any());
    }
}

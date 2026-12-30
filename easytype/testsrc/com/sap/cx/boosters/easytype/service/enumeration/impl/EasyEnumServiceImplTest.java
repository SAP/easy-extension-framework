/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.service.enumeration.impl;

import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.enums.data.EnumValueType;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.enumeration.EnumerationValueModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.session.SessionExecutionBody;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyEnumServiceImpl}.
 * <p>
 * Covers:
 * <ul>
 *   <li>{@code createOrUpdate} when the enum type already exists (no-create path)</li>
 *   <li>{@code createOrUpdate} when the enum type is new (full creation path)</li>
 *   <li>Enum-value creation — new value created, existing value skipped</li>
 *   <li>{@code registerEasyType} always called at the end</li>
 * </ul>
 * </p>
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
public class EasyEnumServiceImplTest {

    private static final String ENUM_CODE = "OrderStatus";
    private static final String ENUM_CODE_ALT = "PaymentStatus";
    private static final String VALUE_CODE = "OPEN";
    private static final String VALUE_CODE_EXISTING = "CLOSED";
    private static final Locale LOCALE_EN = Locale.ENGLISH;

    @Mock
    private TypeService typeService;

    @Mock
    private ModelService modelService;

    @Mock
    private CommonI18NService commonI18NService;

    @Mock
    private EasyTypesRegistry easyTypesRegistry;

    @Mock
    private SessionService sessionService;

    @InjectMocks
    private EasyEnumServiceImpl service;

    @BeforeEach
    void runInSession() {
        lenient().when(sessionService.executeInLocalViewWithParams(anyMap(), any(SessionExecutionBody.class)))
                .thenAnswer(invocation -> invocation.<SessionExecutionBody>getArgument(1).execute());
    }

    @Test
    void createOrUpdate_existingEnum_shouldNotCreateNewModel() {
        EnumerationMetaTypeModel existingModel = mock(EnumerationMetaTypeModel.class);
        when(typeService.getEnumerationTypeForCode(ENUM_CODE)).thenReturn(existingModel);

        EnumType enumType = buildEnumType(ENUM_CODE);

        EnumerationMetaTypeModel result = service.createOrUpdate(enumType);

        assertNotNull(result);
        assertEquals(existingModel, result);
        verify(modelService, never()).create(EnumerationMetaTypeModel.class);
        // registry should always be called
        verify(easyTypesRegistry).registerEasyType(ENUM_CODE);
    }

    @Test
    void createOrUpdate_newEnum_shouldCreateAndSaveModel() {
        when(typeService.getEnumerationTypeForCode(ENUM_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));

        EnumerationMetaTypeModel newModel = mock(EnumerationMetaTypeModel.class);
        when(modelService.create(EnumerationMetaTypeModel.class)).thenReturn(newModel);

        de.hybris.platform.core.model.type.ComposedTypeModel valueType =
                mock(de.hybris.platform.core.model.type.ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(EnumerationValueModel._TYPECODE)).thenReturn(valueType);

        EnumType enumType = buildEnumType(ENUM_CODE);

        EnumerationMetaTypeModel result = service.createOrUpdate(enumType);

        assertNotNull(result);
        verify(modelService).create(EnumerationMetaTypeModel.class);
        verify(newModel).setCode(ENUM_CODE);
        verify(newModel).setExtensionName("easytype");
        verify(modelService).save(newModel);
        verify(easyTypesRegistry).registerEasyType(ENUM_CODE);
    }

    @Test
    void createOrUpdate_newEnum_withValues_shouldCreateEnumValues() {
        when(typeService.getEnumerationTypeForCode(ENUM_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));
        when(typeService.getEnumerationValue(ENUM_CODE, VALUE_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));

        EnumerationMetaTypeModel newModel = mock(EnumerationMetaTypeModel.class);
        when(modelService.create(EnumerationMetaTypeModel.class)).thenReturn(newModel);

        de.hybris.platform.core.model.type.ComposedTypeModel valueType =
                mock(de.hybris.platform.core.model.type.ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(EnumerationValueModel._TYPECODE)).thenReturn(valueType);

        EnumerationValueModel enumValueModel = mock(EnumerationValueModel.class);
        when(modelService.create(ENUM_CODE)).thenReturn(enumValueModel);
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(LOCALE_EN);

        EnumType enumType = buildEnumTypeWithValue(ENUM_CODE, VALUE_CODE, "Open", "en");

        service.createOrUpdate(enumType);

        verify(modelService).create(eq(ENUM_CODE));
        verify(enumValueModel).setCode(VALUE_CODE);
        verify(enumValueModel).setCodeLowerCase(VALUE_CODE.toLowerCase());
        verify(modelService).save(enumValueModel);
    }

    @Test
    void createOrUpdate_newEnum_withExistingValue_shouldSkipValueCreation() {
        when(typeService.getEnumerationTypeForCode(ENUM_CODE_ALT))
                .thenThrow(new UnknownIdentifierException("not found"));
        // value already exists
        when(typeService.getEnumerationValue(ENUM_CODE_ALT, VALUE_CODE_EXISTING))
                .thenReturn(mock(EnumerationValueModel.class));

        EnumerationMetaTypeModel newModel = mock(EnumerationMetaTypeModel.class);
        when(modelService.create(EnumerationMetaTypeModel.class)).thenReturn(newModel);
        de.hybris.platform.core.model.type.ComposedTypeModel valueType =
                mock(de.hybris.platform.core.model.type.ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(anyString())).thenReturn(valueType);

        EnumType enumType = buildEnumTypeWithValue(ENUM_CODE_ALT, VALUE_CODE_EXISTING, "Geschlossen", "de");

        service.createOrUpdate(enumType);

        // modelService.create should NOT be called for the existing value
        verify(modelService, never()).create(eq(ENUM_CODE_ALT));
    }

    @Test
    void createOrUpdate_newEnum_withValueExistingInAnotherEnumType_shouldSaveWithoutUniqueCheck() {
        // Enum type itself is new
        when(typeService.getEnumerationTypeForCode(ENUM_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));
        // Value does NOT exist in this enum type ...
        when(typeService.getEnumerationValue(ENUM_CODE, VALUE_CODE_EXISTING))
                .thenThrow(new UnknownIdentifierException("not found in this type"));

        EnumerationMetaTypeModel newModel = mock(EnumerationMetaTypeModel.class);
        when(modelService.create(EnumerationMetaTypeModel.class)).thenReturn(newModel);
        de.hybris.platform.core.model.type.ComposedTypeModel valueType =
                mock(de.hybris.platform.core.model.type.ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(anyString())).thenReturn(valueType);

        EnumerationValueModel enumValueModel = mock(EnumerationValueModel.class);
        when(modelService.create(ENUM_CODE)).thenReturn(enumValueModel);
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(LOCALE_EN);

        EnumType enumType = buildEnumTypeWithValue(ENUM_CODE, VALUE_CODE_EXISTING, "Cancelled", "en");

        service.createOrUpdate(enumType);

        // the check for unique attributes would find the value of the other enumeration
        verify(sessionService).executeInLocalViewWithParams(
                eq(Map.of("disable.UniqueAttributesValidator.for.types", Set.of(ENUM_CODE))), any());
        verify(modelService).save(enumValueModel);
        verify(easyTypesRegistry).registerEasyType(ENUM_CODE);
    }

    @Test
    void createOrUpdate_existingEnum_noValues_shouldNotCallCreateForValues() {
        EnumerationMetaTypeModel existingModel = mock(EnumerationMetaTypeModel.class);
        when(typeService.getEnumerationTypeForCode(ENUM_CODE)).thenReturn(existingModel);

        // enum with no values
        EnumType enumType = buildEnumType(ENUM_CODE);

        service.createOrUpdate(enumType);

        verify(modelService, never()).create(anyString());
        verify(easyTypesRegistry).registerEasyType(ENUM_CODE);
    }

    private static EnumType buildEnumType(String code) {
        EnumType enumType = new EnumType();
        enumType.setCode(code);
        LocalizedConfig nameConfig = new LocalizedConfig();
        nameConfig.setLang("en");
        nameConfig.setValue(code + " Name");
        enumType.setName(Set.of(nameConfig));
        return enumType;
    }

    private static EnumType buildEnumTypeWithValue(String enumCode, String valueCode, String valueName, String lang) {
        EnumType enumType = buildEnumType(enumCode);
        EnumValueType valueType = new EnumValueType();
        valueType.setCode(valueCode);
        LocalizedConfig nameConfig = new LocalizedConfig();
        nameConfig.setLang(lang);
        nameConfig.setValue(valueName);
        valueType.setName(Set.of(nameConfig));
        enumType.setValues(Set.of(valueType));
        return enumType;
    }
}


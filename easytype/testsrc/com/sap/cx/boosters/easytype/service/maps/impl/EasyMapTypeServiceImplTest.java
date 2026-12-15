/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.service.maps.impl;

import com.sap.cx.boosters.easytype.map.data.MapType;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyMapTypeServiceImpl}.
 * <p>
 * Covers:
 * <ul>
 *   <li>{@code createOrUpdate} when the map type already exists</li>
 *   <li>{@code createOrUpdate} when the map type is new</li>
 *   <li>Verification that argument type and return type are correctly assigned</li>
 * </ul>
 * </p>
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
public class EasyMapTypeServiceImplTest {

    private static final String MAP_CODE = "LocalizedString";
    private static final String MAP_CODE_ALT = "LocalizedInteger";
    private static final String ARGUMENT_TYPE = "Language";
    private static final String ARGUMENT_TYPE_ALT = "Currency";
    private static final String RETURN_TYPE = "java.lang.String";
    private static final String RETURN_TYPE_ALT = "java.lang.Integer";

    @Mock
    private TypeService typeService;

    @Mock
    private ModelService modelService;

    @Mock
    private CommonI18NService commonI18NService;

    @InjectMocks
    private EasyMapTypeServiceImpl service;

    @Test
    void createOrUpdate_existingMapType_shouldReturnExistingModel() {
        MapTypeModel existingModel = mock(MapTypeModel.class);
        when(typeService.getTypeForCode(MAP_CODE)).thenReturn(existingModel);

        MapType mapType = buildMapType(MAP_CODE, ARGUMENT_TYPE, RETURN_TYPE);

        MapTypeModel result = service.createOrUpdate(mapType);

        assertNotNull(result);
        assertEquals(existingModel, result);
        verify(modelService, never()).create(MapTypeModel.class);
    }

    @Test
    void createOrUpdate_newMapType_shouldCreateAndSaveModel() {
        when(typeService.getTypeForCode(MAP_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));

        MapTypeModel newModel = mock(MapTypeModel.class);
        when(modelService.create(MapTypeModel.class)).thenReturn(newModel);

        TypeModel argTypeModel = mock(TypeModel.class);
        TypeModel returnTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(ARGUMENT_TYPE)).thenReturn(argTypeModel);
        when(typeService.getTypeForCode(RETURN_TYPE)).thenReturn(returnTypeModel);
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(Locale.ENGLISH);

        MapType mapType = buildMapType(MAP_CODE, ARGUMENT_TYPE, RETURN_TYPE);

        MapTypeModel result = service.createOrUpdate(mapType);

        assertNotNull(result);
        verify(newModel).setCode(MAP_CODE);
        verify(newModel).setArgumentType(argTypeModel);
        verify(newModel).setReturntype(returnTypeModel);
        verify(newModel).setExtensionName("easytype");
        verify(newModel).setAutocreate(true);
        verify(newModel).setGenerate(false);
        verify(modelService).save(newModel);
    }

    @Test
    void createOrUpdate_newMapType_shouldLookUpBothTypes() {
        when(typeService.getTypeForCode(MAP_CODE_ALT))
                .thenThrow(new UnknownIdentifierException("not found"));

        MapTypeModel newModel = mock(MapTypeModel.class);
        when(modelService.create(MapTypeModel.class)).thenReturn(newModel);

        TypeModel argTypeModel = mock(TypeModel.class);
        TypeModel returnTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(ARGUMENT_TYPE_ALT)).thenReturn(argTypeModel);
        when(typeService.getTypeForCode(RETURN_TYPE_ALT)).thenReturn(returnTypeModel);
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(Locale.ENGLISH);

        service.createOrUpdate(buildMapType(MAP_CODE_ALT, ARGUMENT_TYPE_ALT, RETURN_TYPE_ALT));

        verify(typeService).getTypeForCode(ARGUMENT_TYPE_ALT);
        verify(typeService).getTypeForCode(RETURN_TYPE_ALT);
    }

    private static MapType buildMapType(String code, String argumentType, String returnType) {
        MapType mapType = new MapType();
        mapType.setCode(code);
        mapType.setArgumentType(argumentType);
        mapType.setReturntype(returnType);

        LocalizedConfig nameConfig = new LocalizedConfig();
        nameConfig.setLang("en");
        nameConfig.setValue(code + " Name");
        mapType.setName(Set.of(nameConfig));
        return mapType;
    }
}


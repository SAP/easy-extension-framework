/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.service.collection.impl;

import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.enums.TypeOfCollectionEnum;
import de.hybris.platform.core.model.type.CollectionTypeModel;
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
 * Unit tests for {@link EasyCollectionServiceImpl}.
 * <p>
 * Covers:
 * <ul>
 *   <li>{@code createOrUpdate} when collection type already exists (no-create path)</li>
 *   <li>{@code createOrUpdate} when collection type is new (full creation path)</li>
 *   <li>Verification of element-type and type-of-collection assignment</li>
 * </ul>
 * </p>
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
public class EasyCollectionServiceImplTest {

    private static final String COLLECTION_CODE = "SetOfProducts";
    private static final String COLLECTION_CODE_LIST = "ListOfCategories";
    private static final String COLLECTION_CODE_COLL = "CollectionOfPrices";
    private static final String ELEMENT_TYPE_CODE = "Product";
    private static final String ELEMENT_TYPE_CODE_LIST = "Category";
    private static final String ELEMENT_TYPE_CODE_COLL = "Price";
    private static final String TYPE_OF_COLLECTION = "set";

    @Mock
    private TypeService typeService;

    @Mock
    private ModelService modelService;

    @Mock
    private CommonI18NService commonI18NService;

    @InjectMocks
    private EasyCollectionServiceImpl service;

    @Test
    void createOrUpdate_existingCollection_shouldReturnExistingModel() {
        CollectionTypeModel existingModel = mock(CollectionTypeModel.class);
        when(typeService.getTypeForCode(COLLECTION_CODE)).thenReturn(existingModel);

        Collection collection = buildCollection(COLLECTION_CODE, ELEMENT_TYPE_CODE, TYPE_OF_COLLECTION);

        CollectionTypeModel result = service.createOrUpdate(collection);

        assertNotNull(result);
        assertEquals(existingModel, result);
        verify(modelService, never()).create(CollectionTypeModel.class);
    }

    @Test
    void createOrUpdate_newCollection_shouldCreateAndSaveModel() {
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(Locale.ENGLISH);
        when(typeService.getTypeForCode(COLLECTION_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));

        CollectionTypeModel newModel = mock(CollectionTypeModel.class);
        when(modelService.create(CollectionTypeModel.class)).thenReturn(newModel);

        TypeModel elementTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(ELEMENT_TYPE_CODE)).thenReturn(elementTypeModel);

        Collection collection = buildCollection(COLLECTION_CODE, ELEMENT_TYPE_CODE, TYPE_OF_COLLECTION);

        CollectionTypeModel result = service.createOrUpdate(collection);

        assertNotNull(result);
        verify(newModel).setCode(COLLECTION_CODE);
        verify(newModel).setElementType(elementTypeModel);
        verify(newModel).setTypeOfCollection(TypeOfCollectionEnum.SET);
        verify(newModel).setExtensionName("easytype");
        verify(newModel).setAutocreate(true);
        verify(newModel).setGenerate(false);
        verify(modelService).save(newModel);
    }

    @Test
    void createOrUpdate_newCollection_listType_shouldSetCorrectEnum() {
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(Locale.ENGLISH);
        when(typeService.getTypeForCode(COLLECTION_CODE_LIST))
                .thenThrow(new UnknownIdentifierException("not found"));

        CollectionTypeModel newModel = mock(CollectionTypeModel.class);
        when(modelService.create(CollectionTypeModel.class)).thenReturn(newModel);

        TypeModel elementTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(ELEMENT_TYPE_CODE_LIST)).thenReturn(elementTypeModel);

        Collection collection = buildCollection(COLLECTION_CODE_LIST, ELEMENT_TYPE_CODE_LIST, "list");

        service.createOrUpdate(collection);

        verify(newModel).setTypeOfCollection(TypeOfCollectionEnum.LIST);
    }

    @Test
    void createOrUpdate_newCollection_collectionType_shouldSetCorrectEnum() {
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(Locale.ENGLISH);
        when(typeService.getTypeForCode(COLLECTION_CODE_COLL))
                .thenThrow(new UnknownIdentifierException("not found"));

        CollectionTypeModel newModel = mock(CollectionTypeModel.class);
        when(modelService.create(CollectionTypeModel.class)).thenReturn(newModel);

        TypeModel elementTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(ELEMENT_TYPE_CODE_COLL)).thenReturn(elementTypeModel);

        Collection collection = buildCollection(COLLECTION_CODE_COLL, ELEMENT_TYPE_CODE_COLL, "collection");

        service.createOrUpdate(collection);

        verify(newModel).setTypeOfCollection(TypeOfCollectionEnum.COLLECTION);
    }

    private static Collection buildCollection(String code, String elementType, String typeOfCollection) {
        Collection collection = new Collection();
        collection.setCode(code);
        collection.setElementType(elementType);
        collection.setTypeOfCollection(typeOfCollection);

        LocalizedConfig nameConfig = new LocalizedConfig();
        nameConfig.setLang("en");
        nameConfig.setValue(code + " Name");
        collection.setName(Set.of(nameConfig));
        return collection;
    }
}


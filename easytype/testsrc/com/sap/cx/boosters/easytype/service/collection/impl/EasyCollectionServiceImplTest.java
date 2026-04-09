/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.service.collection.impl;

import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.enums.TypeOfCollectionEnum;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Locale;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
@RunWith(MockitoJUnitRunner.class)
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

    // easyTypesRegistry is part of AbstractEasyTypeService and injected by Mockito's @InjectMocks
    @Mock
    @SuppressWarnings("unused")
    private EasyTypesRegistry easyTypesRegistry;

    @InjectMocks
    private EasyCollectionServiceImpl service;

    @Before
    public void setUp() {
        when(commonI18NService.getLocaleForIsoCode("en")).thenReturn(Locale.ENGLISH);
    }

    // -----------------------------------------------------------------------
    // Already existing collection
    // -----------------------------------------------------------------------

    @Test
    public void createOrUpdate_existingCollection_shouldReturnExistingModel() {
        CollectionTypeModel existingModel = mock(CollectionTypeModel.class);
        when(typeService.getTypeForCode(COLLECTION_CODE)).thenReturn(existingModel);

        Collection collection = buildCollection(COLLECTION_CODE, ELEMENT_TYPE_CODE, TYPE_OF_COLLECTION);

        CollectionTypeModel result = service.createOrUpdate(collection);

        assertNotNull(result);
        assertEquals(existingModel, result);
        verify(modelService, never()).create(CollectionTypeModel.class);
    }

    // -----------------------------------------------------------------------
    // New collection creation
    // -----------------------------------------------------------------------

    @Test
    public void createOrUpdate_newCollection_shouldCreateAndSaveModel() {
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
    public void createOrUpdate_newCollection_listType_shouldSetCorrectEnum() {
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
    public void createOrUpdate_newCollection_collectionType_shouldSetCorrectEnum() {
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

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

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


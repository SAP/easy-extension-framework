package com.sap.cx.boosters.easytype.service.types.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.map.data.MapType;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;

import static org.easymock.EasyMock.mock;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyTypeSystemServiceImplUnitTest {

    @InjectMocks
    private EasyTypeSystemService easyTypeSystemService;

    @Mock
    private EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService;

    @Mock
    private EasyTypeService<Collection, CollectionTypeModel> easyCollectionService;

    @Mock
    private EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService;

    @Mock
    private EasyTypeService<MapType, MapTypeModel> easyMapTypeService;

    @Mock
    private EasyTypeService<Relation, RelationMetaTypeModel> easyRelationsService;

    @Before
    public void setUp() throws Exception {
        easyTypeSystemService = new EasyTypeSystemServiceImpl();
        openMocks(this).close();
        doReturn(mock(EnumerationMetaTypeModel.class)).when(easyEnumService).createOrUpdate(any());
        doReturn(mock(CollectionTypeModel.class)).when(easyCollectionService).createOrUpdate(any());
        doReturn(mock(ComposedTypeModel.class)).when(easyItemTypeService).createOrUpdate(any());
        doReturn(mock(MapTypeModel.class)).when(easyMapTypeService).createOrUpdate(any());
        doReturn(mock(RelationMetaTypeModel.class)).when(easyRelationsService).createOrUpdate(any());
    }

    @Test
    public void getDefinition_ItemType() throws IOException {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_ItemType.json")).getPath();
        assertNotNull(path);
        EasyTypeDefinition definition = easyTypeSystemService.getDefinition(Path.of(path));
        assertNotNull(definition);
        Set<ItemType> itemtypes = definition.getItemtypes();
        assertNotNull(itemtypes);
        assertFalse(itemtypes.isEmpty());
        assertEquals(1, itemtypes.size());
        ItemType itemType = itemtypes.iterator().next();
        assertNotNull(itemType);
        assertEquals("Product", itemType.getCode());
        assertEquals("ExtendedProductModelB", itemType.getModelClassName());
        assertEquals("de.hybris.platform.core.model.product.ProductModel", itemType.getSuperTypeModelClass());

        Set<AttributeType> attributes = itemType.getAttributes();
        assertNotNull(attributes);
        assertFalse(attributes.isEmpty());
        assertEquals(1, attributes.size());
        AttributeType attribute = attributes.iterator().next();
        assertNotNull(attribute);
        assertEquals("technicalCategory", attribute.getQualifier());
        assertEquals("java.lang.String", attribute.getType());

        Set<LocalizedConfig> attributeNameConfigs = attribute.getName();
        assertNotNull(attributeNameConfigs);
        assertFalse(attributeNameConfigs.isEmpty());
        LocalizedConfig attributeNameConfig = attributeNameConfigs.iterator().next();
        assertNotNull(attributeNameConfig);
        assertEquals("en", attributeNameConfig.getLang());
        assertEquals("Technical Category", attributeNameConfig.getValue());

        ModifiersType modifiers = attribute.getModifiers();
        assertNotNull(modifiers);
        assertEquals(true, modifiers.getWrite());
        assertEquals(false, modifiers.getUnique());
        assertEquals(false, modifiers.getInitial());
        assertEquals(true, modifiers.getOptional());
    }

    @Test
    public void getDefinition_NoContent() throws IOException {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_NoContent.json")).getPath();
        assertNotNull(path);
        EasyTypeDefinition definition = easyTypeSystemService.getDefinition(Path.of(path));
        assertNotNull(definition);
        Set<ItemType> itemtypes = definition.getItemtypes();
        assertNull(itemtypes);
    }

    @Test
    public void getDefinition_EmptyItemTypesList() throws IOException {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_EmptyItemTypesList.json")).getPath();
        assertNotNull(path);
        EasyTypeDefinition definition = easyTypeSystemService.getDefinition(Path.of(path));
        assertNotNull(definition);
        assertNotNull(definition.getItemtypes());
        assertTrue(definition.getItemtypes().isEmpty());
    }

    @Test
    public void getDefinition_EmptyEasyTypes() throws IOException {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_EmptyEasyTypes.json")).getPath();
        assertNotNull(path);
        EasyTypeDefinition definition = easyTypeSystemService.getDefinition(Path.of(path));
        assertNotNull(definition);

        assertNotNull(definition.getCollectiontypes());
        assertTrue(definition.getCollectiontypes().isEmpty());

        assertNotNull(definition.getEnumtypes());
        assertTrue(definition.getEnumtypes().isEmpty());

        assertNotNull(definition.getMaptypes());
        assertTrue(definition.getMaptypes().isEmpty());

        assertNotNull(definition.getRelations());
        assertTrue(definition.getRelations().isEmpty());

        assertNotNull(definition.getItemtypes());
        assertTrue(definition.getItemtypes().isEmpty());
    }

    @Test
    public void getDefinition_Collection() throws IOException {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_Collection.json")).getPath();
        assertNotNull(path);
        EasyTypeDefinition definition = easyTypeSystemService.getDefinition(Path.of(path));
        assertNotNull(definition);

        Set<Collection> collections = definition.getCollectiontypes();
        assertNotNull(collections);
        assertFalse(collections.isEmpty());
        assertEquals(1, collections.size());
        Collection collection = collections.iterator().next();
        assertNotNull(collection);

        assertEquals("SetOfProducts", collection.getCode());
        assertEquals("Product", collection.getElementType());
        assertEquals("set", collection.getTypeOfCollection());

        Set<LocalizedConfig> collectionNameConfigs = collection.getName();
        assertNotNull(collectionNameConfigs);
        assertFalse(collectionNameConfigs.isEmpty());
        LocalizedConfig collectionNameConfig = collectionNameConfigs.iterator().next();
        assertNotNull(collectionNameConfig);
        assertEquals("en", collectionNameConfig.getLang());
        assertEquals("Set of products", collectionNameConfig.getValue());

        Set<LocalizedConfig> collectionDescriptionConfigs = collection.getDescription();
        assertNotNull(collectionDescriptionConfigs);
        assertFalse(collectionDescriptionConfigs.isEmpty());
        LocalizedConfig collectionDescriptionConfig = collectionDescriptionConfigs.iterator().next();
        assertNotNull(collectionDescriptionConfig);
        assertEquals("en", collectionDescriptionConfig.getLang());
        assertEquals("The collection containing a set of products", collectionDescriptionConfig.getValue());
    }

    // -----------------------------------------------------------------------
    // createOrUpdateEasyTypes — delegate path and error-swallowing behaviour
    // -----------------------------------------------------------------------

    @Test
    public void createOrUpdateEasyTypes_shouldDelegateToAllServiceTypes() throws Exception {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_ItemType.json")).getPath();

        easyTypeSystemService.createOrUpdateEasyTypes(Path.of(path));

        // The JSON contains an item type → easyItemTypeService.createOrUpdate should be called
        verify(easyItemTypeService, times(1)).createOrUpdate(any());
        // No enum, collection, map, or relation in that file
        verify(easyEnumService, never()).createOrUpdate(any());
        verify(easyCollectionService, never()).createOrUpdate(any());
        verify(easyMapTypeService, never()).createOrUpdate(any());
        verify(easyRelationsService, never()).createOrUpdate(any());
    }

    @Test
    public void createOrUpdateEasyTypes_whenServiceThrows_shouldNotPropagateException() throws Exception {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_ItemType.json")).getPath();

        // Simulate a failure inside the item type service
        doThrow(new EasyCoreException("Simulated failure")).when(easyItemTypeService).createOrUpdate(any());

        // Must NOT throw — errors are swallowed and logged
        easyTypeSystemService.createOrUpdateEasyTypes(Path.of(path));

        verify(easyItemTypeService, times(1)).createOrUpdate(any());
    }

    @Test
    public void createOrUpdateEasyTypes_emptyDefinition_shouldNotCallAnyService() throws Exception {
        String path = Objects.requireNonNull(this.getClass().getResource("/easytype/test/parseeasytypes/getDefinition_EmptyEasyTypes.json")).getPath();

        easyTypeSystemService.createOrUpdateEasyTypes(Path.of(path));

        verify(easyItemTypeService, never()).createOrUpdate(any());
        verify(easyEnumService, never()).createOrUpdate(any());
        verify(easyCollectionService, never()).createOrUpdate(any());
        verify(easyMapTypeService, never()).createOrUpdate(any());
        verify(easyRelationsService, never()).createOrUpdate(any());
    }

}



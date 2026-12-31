/*
 * Copyright (c) 2024. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.persistence.data.PersistenceType;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.service.itemtype.EasyIndexService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutor;
import de.hybris.bootstrap.ddl.jdbc.JdbcType;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.user.TitleModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.ddlutils.model.Column;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyItemTypeServiceImpl}.
 * <p>
 * Focuses on the pieces of logic that can be covered without a running platform tenant:
 * <ul>
 *   <li>{@code createOrUpdate} — new item-type path (supertype defaulting, extensionName, registry call)</li>
 *   <li>{@code createOrUpdate} — existing item-type path (no-create guard)</li>
 *   <li>{@code setPersistenceInfoForAttribute} — property vs. dynamic dispatch + unsupported type guard</li>
 *   <li>{@code setModifiers} — verifies the fixed autocreate/generate behavior (bug fix regression test)</li>
 * </ul>
 * Note: DDL generation, column creation, and the {@code NotFoundException / CannotCompileException}
 * paths require a running platform and are covered by the integration tests.
 * </p>
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
public class EasyItemTypeServiceImplTest {

    private static final String ITEM_CODE = "EasyProduct";
    private static final String ITEM_CODE_WITH_SUPERTYPE = "EasyOrder";
    private static final String QUALIFIER = "customAttr";
    private static final String QUALIFIER_DYNAMIC = "computedAttr";
    private static final String TYPE_STRING = "java.lang.String";
    private static final String TYPE_INTEGER = "java.lang.Integer";

    @Mock
    private EasySQLGenerator easySQLGenerator;

    @Mock
    private TypeService typeService;

    @Mock
    private ModelService modelService;

    @Mock
    private EasyTypesRegistry easyTypesRegistry;

    @Mock
    private EasyTypePersistenceService easyTypePersistenceService;

    @Mock
    private EasyPersistenceUtil easyPersistenceUtil;

    @Mock
    private EasyIndexService easyIndexService;

    @InjectMocks
    private EasyItemTypeServiceImpl service;

    @Test
    void createOrUpdate_newItemType_shouldCreateAndSaveModel() {
        when(typeService.getComposedTypeForCode(ITEM_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));
        when(typeService.getComposedTypeForCode(EasytypeConstants.GENERIC_ITEM))
                .thenReturn(mock(ComposedTypeModel.class));

        ComposedTypeModel newModel = mock(ComposedTypeModel.class);
        when(modelService.create(ComposedTypeModel.class)).thenReturn(newModel);

        when(easyTypePersistenceService.getDeploymentTypeCode(ITEM_CODE)).thenReturn((short) 14001);

        // stub SQL generator — return representative SQL strings so the executor calls are reached
        when(easySQLGenerator.generateYDeploymentsInsertSQL(any())).thenReturn("INSERT INTO ydeployments ...");
        when(easySQLGenerator.generateDDLForType(anyString(), anyString(), anyString(), nullable(String.class), anyBoolean()))
                .thenReturn("CREATE TABLE easyproducts ...");
        when(easySQLGenerator.generateTypeUpdateSQL(any())).thenReturn("UPDATE composedtypes ...");

        // stub DB executor so the generated SQL is silently consumed
        HybrisDbScriptsExecutor executor = mock(HybrisDbScriptsExecutor.class);
        when(easyPersistenceUtil.getDBScriptExecutor()).thenReturn(executor);

        ItemType itemType = buildItemType(ITEM_CODE, null);


        service.createOrUpdate(itemType);

        verify(newModel).setCode(ITEM_CODE);
        verify(newModel).setExtensionName("easytype");
        verify(modelService).save(newModel);
        verify(easyTypesRegistry).registerEasyType(ITEM_CODE);
        // The platform must know the table of the new type before
        final InOrder order = inOrder(easyTypePersistenceService, easyIndexService);
        order.verify(easyTypePersistenceService).clearComposedType(ITEM_CODE);
        order.verify(easyIndexService).createIndexes(itemType);
    }

    @Test
    void createOrUpdate_newItemType_withExplicitSuperType_shouldUseThatSuperType() {
        String superTypeCode = "Product";
        when(typeService.getComposedTypeForCode(ITEM_CODE_WITH_SUPERTYPE))
                .thenThrow(new UnknownIdentifierException("not found"));

        ComposedTypeModel superTypeModel = mock(ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(superTypeCode)).thenReturn(superTypeModel);

        ComposedTypeModel newModel = mock(ComposedTypeModel.class);
        when(modelService.create(ComposedTypeModel.class)).thenReturn(newModel);

        ItemType itemType = buildItemType(ITEM_CODE_WITH_SUPERTYPE, superTypeCode);
        itemType.setDeployment(null); // no deployment for subtype

        service.createOrUpdate(itemType);

        verify(newModel).setSuperType(superTypeModel);
        // No DDL creation for non-GenericItem subtypes
        verify(easyTypePersistenceService, never()).getDeploymentTypeCode(anyString());
    }

    @Test
    void createAttribute_readOnlyAttribute_shouldStillSetAutocreateAndGenerateTrue() {
        // Arrange — an attribute with write=false (read-only)
        when(typeService.getAttributeDescriptor(ITEM_CODE, QUALIFIER))
                .thenThrow(new UnknownIdentifierException("not found"));

        ComposedTypeModel enclosingType = mock(ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(ITEM_CODE)).thenReturn(enclosingType);

        TypeModel attrTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode("java.lang.String")).thenReturn(attrTypeModel);

        AttributeDescriptorModel descriptorModel = mock(AttributeDescriptorModel.class);
        when(modelService.create(AttributeDescriptorModel.class)).thenReturn(descriptorModel);

        // stub easyPersistenceUtil so addColumnForAttribute does not NPE
        JdbcType jdbcType = mock(JdbcType.class);
        when(easyPersistenceUtil.getColumnTypeForAttributeType(nullable(TypeModel.class))).thenReturn(jdbcType);
        when(easyPersistenceUtil.createColumn(anyString(), any(JdbcType.class), anyBoolean(), anyBoolean()))
                .thenReturn(mock(Column.class));

        AttributeType attribute = buildAttribute(QUALIFIER, TYPE_STRING, false /* write=false */);

        java.util.List<org.apache.ddlutils.model.Column> columns = new java.util.ArrayList<>();
        java.util.List<org.apache.ddlutils.model.Column> localizedColumns = new java.util.ArrayList<>();

        service.createAttribute(ITEM_CODE, attribute, columns, localizedColumns);

        // Even though write=false, autocreate and generate must be true (column creation independent of writability)
        verify(descriptorModel).setAutocreate(true);
        verify(descriptorModel).setGenerate(true);
        verify(descriptorModel).setWritable(false);
    }

    @Test
    void createAttribute_writableAttribute_shouldAlsoSetAutocreateAndGenerateTrue() {
        when(typeService.getAttributeDescriptor(ITEM_CODE, QUALIFIER))
                .thenThrow(new UnknownIdentifierException("not found"));

        ComposedTypeModel enclosingType = mock(ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(ITEM_CODE)).thenReturn(enclosingType);

        TypeModel attrTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode("java.lang.String")).thenReturn(attrTypeModel);

        AttributeDescriptorModel descriptorModel = mock(AttributeDescriptorModel.class);
        when(modelService.create(AttributeDescriptorModel.class)).thenReturn(descriptorModel);

        // stub easyPersistenceUtil so addColumnForAttribute does not NPE
        JdbcType jdbcType = mock(JdbcType.class);
        when(easyPersistenceUtil.getColumnTypeForAttributeType(nullable(TypeModel.class))).thenReturn(jdbcType);
        when(easyPersistenceUtil.createColumn(anyString(), any(JdbcType.class), anyBoolean(), anyBoolean()))
                .thenReturn(mock(Column.class));

        AttributeType attribute = buildAttribute(QUALIFIER, TYPE_STRING, true /* write=true */);

        service.createAttribute(ITEM_CODE, attribute, new java.util.ArrayList<>(), new java.util.ArrayList<>());

        verify(descriptorModel).setAutocreate(true);
        verify(descriptorModel).setGenerate(true);
        verify(descriptorModel).setWritable(true);
    }

    @Test
    void createAttribute_unsupportedPersistenceType_shouldThrowUnsupportedOperationException() {
        when(typeService.getAttributeDescriptor(ITEM_CODE, QUALIFIER))
                .thenThrow(new UnknownIdentifierException("not found"));

        ComposedTypeModel enclosingType = mock(ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(ITEM_CODE)).thenReturn(enclosingType);

        TypeModel attrTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(TYPE_STRING)).thenReturn(attrTypeModel);

        when(modelService.create(AttributeDescriptorModel.class))
                .thenReturn(mock(AttributeDescriptorModel.class));

        AttributeType attribute = buildAttribute(QUALIFIER, TYPE_STRING, true);
        PersistenceType persistenceType = new PersistenceType();
        persistenceType.setType("unsupportedType");
        attribute.setPersistence(persistenceType);

        assertThrows(UnsupportedOperationException.class,
                () -> service.createAttribute(ITEM_CODE, attribute, new java.util.ArrayList<>(), new java.util.ArrayList<>()));
    }

    @Test
    void createAttribute_dynamicPersistence_shouldSetAttributeHandler() {
        when(typeService.getAttributeDescriptor(ITEM_CODE, QUALIFIER_DYNAMIC))
                .thenThrow(new UnknownIdentifierException("not found"));

        ComposedTypeModel enclosingType = mock(ComposedTypeModel.class);
        when(typeService.getComposedTypeForCode(ITEM_CODE)).thenReturn(enclosingType);

        TypeModel attrTypeModel = mock(TypeModel.class);
        when(typeService.getTypeForCode(TYPE_INTEGER)).thenReturn(attrTypeModel);

        AttributeDescriptorModel descriptorModel = mock(AttributeDescriptorModel.class);
        when(modelService.create(AttributeDescriptorModel.class)).thenReturn(descriptorModel);

        AttributeType attribute = buildAttribute(QUALIFIER_DYNAMIC, TYPE_INTEGER, true);
        PersistenceType persistenceType = new PersistenceType();
        persistenceType.setType("dynamic");
        persistenceType.setAttributeHandler("myCustomAttributeHandler");
        attribute.setPersistence(persistenceType);

        service.createAttribute(ITEM_CODE, attribute, new java.util.ArrayList<>(), new java.util.ArrayList<>());

        verify(descriptorModel).setProperty(false);
        verify(descriptorModel).setAttributeHandler("myCustomAttributeHandler");
    }

    @Test
    void createOrUpdate_catalogAwareTrue_shouldSetCatalogItemTypeTrue() {
        when(typeService.getComposedTypeForCode(ITEM_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));
        when(typeService.getComposedTypeForCode(EasytypeConstants.GENERIC_ITEM))
                .thenReturn(mock(ComposedTypeModel.class));

        ComposedTypeModel newModel = mock(ComposedTypeModel.class);
        when(modelService.create(ComposedTypeModel.class)).thenReturn(newModel);
        when(easyTypePersistenceService.getDeploymentTypeCode(ITEM_CODE)).thenReturn((short) 14001);
        when(easySQLGenerator.generateYDeploymentsInsertSQL(any())).thenReturn("INSERT INTO ydeployments ...");
        when(easySQLGenerator.generateDDLForType(anyString(), anyString(), anyString(), nullable(String.class), anyBoolean()))
                .thenReturn("CREATE TABLE ...");
        when(easySQLGenerator.generateTypeUpdateSQL(any())).thenReturn("UPDATE composedtypes ...");
        HybrisDbScriptsExecutor executor = mock(HybrisDbScriptsExecutor.class);
        when(easyPersistenceUtil.getDBScriptExecutor()).thenReturn(executor);

        ItemType itemType = buildItemType(ITEM_CODE, null);
        itemType.setCatalogAware(true);

        service.createOrUpdate(itemType);

        verify(newModel).setCatalogItemType(true);
    }

    @Test
    void createOrUpdate_catalogAwareFalseOrNull_shouldSetCatalogItemTypeFalse() {
        when(typeService.getComposedTypeForCode(ITEM_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));
        when(typeService.getComposedTypeForCode(EasytypeConstants.GENERIC_ITEM))
                .thenReturn(mock(ComposedTypeModel.class));

        ComposedTypeModel newModel = mock(ComposedTypeModel.class);
        when(modelService.create(ComposedTypeModel.class)).thenReturn(newModel);
        when(easyTypePersistenceService.getDeploymentTypeCode(ITEM_CODE)).thenReturn((short) 14001);
        when(easySQLGenerator.generateYDeploymentsInsertSQL(any())).thenReturn("INSERT INTO ydeployments ...");
        when(easySQLGenerator.generateDDLForType(anyString(), anyString(), anyString(), nullable(String.class), anyBoolean()))
                .thenReturn("CREATE TABLE ...");
        when(easySQLGenerator.generateTypeUpdateSQL(any())).thenReturn("UPDATE composedtypes ...");
        HybrisDbScriptsExecutor executor = mock(HybrisDbScriptsExecutor.class);
        when(easyPersistenceUtil.getDBScriptExecutor()).thenReturn(executor);

        ItemType itemType = buildItemType(ITEM_CODE, null);
        // catalogAware left null (default from buildItemType)

        service.createOrUpdate(itemType);

        verify(newModel).setCatalogItemType(false);
    }

    @Test
    void createOrUpdate_withCatalogVersionAndUniqueKeyQualifiers_shouldWireAttributeDescriptors() {
        when(typeService.getComposedTypeForCode(ITEM_CODE))
                .thenThrow(new UnknownIdentifierException("not found"));
        when(typeService.getComposedTypeForCode(EasytypeConstants.GENERIC_ITEM))
                .thenReturn(mock(ComposedTypeModel.class));

        ComposedTypeModel newModel = mock(ComposedTypeModel.class);
        when(modelService.create(ComposedTypeModel.class)).thenReturn(newModel);
        when(easyTypePersistenceService.getDeploymentTypeCode(ITEM_CODE)).thenReturn((short) 14001);
        when(easySQLGenerator.generateYDeploymentsInsertSQL(any())).thenReturn("INSERT ...");
        when(easySQLGenerator.generateDDLForType(anyString(), anyString(), anyString(), nullable(String.class), anyBoolean()))
                .thenReturn("CREATE TABLE ...");
        when(easySQLGenerator.generateTypeUpdateSQL(any())).thenReturn("UPDATE ...");
        HybrisDbScriptsExecutor executor = mock(HybrisDbScriptsExecutor.class);
        when(easyPersistenceUtil.getDBScriptExecutor()).thenReturn(executor);

        AttributeDescriptorModel cvDescriptor = mock(AttributeDescriptorModel.class);
        AttributeDescriptorModel ukDescriptor = mock(AttributeDescriptorModel.class);
        when(typeService.getAttributeDescriptor(ITEM_CODE, "catalogVersion")).thenReturn(cvDescriptor);
        when(typeService.getAttributeDescriptor(ITEM_CODE, "id")).thenReturn(ukDescriptor);

        ItemType itemType = buildItemType(ITEM_CODE, null);
        itemType.setCatalogAware(true);
        itemType.setCatalogVersionAttributeQualifier("catalogVersion");
        itemType.setUniqueKeyAttributeQualifier("id");

        service.createOrUpdate(itemType);

        verify(newModel).setCatalogVersionAttribute(cvDescriptor);
        verify(newModel).setUniqueKeyAttributes(java.util.Collections.singletonList(ukDescriptor));
    }

    private static ItemType buildItemType(final String code, final String superType) {
        ItemType itemType = new ItemType();
        itemType.setCode(code);
        itemType.setSuperType(superType);
        itemType.setAutocreate(true);
        itemType.setGenerate(true);

        if (superType == null) {
            // default deployment for GenericItem-based types
            com.sap.cx.boosters.easytype.persistence.data.DeploymentType deployment =
                    new com.sap.cx.boosters.easytype.persistence.data.DeploymentType();
            deployment.setTable("easyproducts");
            itemType.setDeployment(deployment);
        }
        return itemType;
    }

    private static AttributeType buildAttribute(final String qualifier, final String type, final boolean writable) {
        AttributeType attribute = new AttributeType();
        attribute.setQualifier(qualifier);
        attribute.setType(type);

        ModifiersType modifiers = new ModifiersType();
        modifiers.setWrite(writable);
        modifiers.setRead(true);
        modifiers.setOptional(true);
        modifiers.setUnique(false);
        modifiers.setInitial(false);
        attribute.setModifiers(modifiers);

        // default persistence = property
        PersistenceType persistenceType = new PersistenceType();
        persistenceType.setType(EasytypeConstants.PERSISTENCE_TYPE_PROPERTY);
        attribute.setPersistence(persistenceType);

        return attribute;
    }

    @Test
    void createOrUpdate_typeOfOtherNode_shouldLearnTable() {
        final ComposedTypeModel existing = mock(ComposedTypeModel.class);
        when(existing.getExtensionName()).thenReturn("easytype");
        when(typeService.getComposedTypeForCode(ITEM_CODE)).thenReturn(existing);
        final ItemType itemType = typeWithDeployment();
        when(easyTypePersistenceService.isTableKnown(ITEM_CODE)).thenReturn(false);

        service.createOrUpdate(itemType);

        final InOrder order = inOrder(easyTypePersistenceService, modelService, easyIndexService);
        order.verify(easyTypePersistenceService).updatePersistenceInfo(ITEM_CODE, (short) 14001);
        order.verify(modelService).refresh(existing);
        order.verify(easyIndexService).createIndexes(itemType);
    }

    @Test
    void createOrUpdate_knownType_shouldNotReadDeployment() {
        final ComposedTypeModel existing = mock(ComposedTypeModel.class);
        when(existing.getExtensionName()).thenReturn("easytype");
        when(typeService.getComposedTypeForCode(ITEM_CODE)).thenReturn(existing);
        when(easyTypePersistenceService.isTableKnown(ITEM_CODE)).thenReturn(true);

        service.createOrUpdate(typeWithDeployment());

        verify(easyTypePersistenceService, never()).updatePersistenceInfo(any(), any());
    }

    @Test
    void createOrUpdate_typeOfARemovedExtension_shouldGetTheClassOfTheEasyExtension() {
        final ComposedTypeModel existing = mock(ComposedTypeModel.class);
        when(existing.getExtensionName()).thenReturn("agenticconnector");
        when(typeService.getComposedTypeForCode("EasyTitle")).thenReturn(existing);
        // The type has no class any more, so this is the one of its super type
        doReturn(TitleModel.class).when(easyTypesRegistry).getModelClass("EasyTitle");
        when(easyTypesRegistry.hasOwnModelClass("EasyTitle")).thenReturn(true);

        service.createOrUpdate(buildItemType("EasyTitle", "Title"));

        verify(easyTypesRegistry).registerEasyType("EasyTitle");
        verify(easyTypesRegistry, never()).registerEasyType(any(), any());
    }

    @ParameterizedTest(name = "attribute of {0}, handler {1}: the new handler is used = {2}")
    @CsvSource({"easytype, oldHandler, true", "easytype, newHandler, false", "easytype, , false", "basecommerce, oldHandler, false"})
    void createAttribute_newVersionWithAnotherHandler_shouldUseIt(final String extensionName, final String oldHandler, final boolean expected) {
        final AttributeDescriptorModel existing = mock(AttributeDescriptorModel.class);
        lenient().when(existing.getExtensionName()).thenReturn(extensionName);
        when(existing.getAttributeHandler()).thenReturn(oldHandler);
        when(typeService.getAttributeDescriptor(ITEM_CODE, QUALIFIER_DYNAMIC)).thenReturn(existing);
        final PersistenceType persistence = new PersistenceType();
        persistence.setType(EasytypeConstants.PERSISTENCE_TYPE_DYNAMIC);
        persistence.setAttributeHandler("newHandler");
        final AttributeType attribute = new AttributeType();
        attribute.setQualifier(QUALIFIER_DYNAMIC);
        attribute.setPersistence(persistence);

        service.createAttribute(ITEM_CODE, attribute, new java.util.ArrayList<>(), new java.util.ArrayList<>());

        verify(existing, times(expected ? 1 : 0)).setAttributeHandler("newHandler");
        verify(modelService, times(expected ? 1 : 0)).save(existing);
    }

    private static ItemType typeWithDeployment() {
        final ItemType itemType = new ItemType();
        itemType.setCode(ITEM_CODE);
        final DeploymentType deployment = new DeploymentType();
        deployment.setTable("items");
        deployment.setTypecode(14001);
        itemType.setDeployment(deployment);
        return itemType;
    }
}

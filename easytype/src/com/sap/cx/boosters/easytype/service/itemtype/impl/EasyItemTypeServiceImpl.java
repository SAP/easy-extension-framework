/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.service.AbstractPersistentEasyTypeService;
import com.sap.cx.boosters.easytype.service.itemtype.EasyIndexService;
import de.hybris.bootstrap.typesystem.dto.AttributeModifierDTO;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import javassist.CannotCompileException;
import javassist.NotFoundException;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Database;
import org.apache.ddlutils.model.Table;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.GENERIC_ITEM;

/**
 * The composedTypeCode Easy item composedTypeCode service.
 */
public class EasyItemTypeServiceImpl extends AbstractPersistentEasyTypeService<ItemType, ComposedTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImpl.class);

    private EasyIndexService easyIndexService;

    @Override
    public ComposedTypeModel createOrUpdate(ItemType type) {

        final String itemTypeCode = type.getCode();
        ComposedTypeModel itemType;
        try {

            // NOTE: I don't know here if it's install or re-install event

            itemType = typeService.getComposedTypeForCode(itemTypeCode);

            updateExistingItemType(type, itemType);
            learnTable(type);

        } catch (UnknownIdentifierException exception) {

            LOG.info("No existing Item composedTypeCode found with code '{}', creating new ...", itemTypeCode);
            itemType = modelService.create(ComposedTypeModel.class);
            itemType.setCode(itemTypeCode);

            updateNameAndDescription(type, itemType, type.getCode());

            itemType.setAutocreate(BooleanUtils.isTrue(type.getAutocreate()));
            itemType.setGenerate(BooleanUtils.isTrue(type.getGenerate()));

            String superTypeCode = GENERIC_ITEM;
            if (null != type.getSuperType()) {
                superTypeCode = type.getSuperType();
            }
            itemType.setSuperType(typeService.getComposedTypeForCode(superTypeCode));
            itemType.setSingleton(false);
            itemType.setCatalogItemType(BooleanUtils.isTrue(type.getCatalogAware()));
            itemType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            final Short deploymentTypeCode = getDeploymentTypeCode(type);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                createDeployment(type, deploymentTypeCode.toString());
            }

            modelService.save(itemType);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                associateTypeCodeAndTable(itemTypeCode, deploymentTypeCode.toString());
            }

            if (deploymentTypeCode != null) {
                easyTypePersistenceService.updatePersistenceInfo(itemTypeCode, deploymentTypeCode);
            }

            easyTypesRegistry.registerEasyType(itemTypeCode);

            LOG.info("Item composedTypeCode '{}'  created...", itemTypeCode);

        } catch (NotFoundException | CannotCompileException e) {
            throw new EasyExtensionTaskProcessingException(e.getMessage(), e);
        }

        LOG.debug("Creating attribute descriptors for item composedTypeCode '{}' ...", itemTypeCode);
        createAttributes(type);
        applyCatalogSettings(type, itemType);
        easyTypePersistenceService.clearComposedType(itemTypeCode);
        // Not before, because only now the platform knows the table of a new type, and the model must be read again to
        // have the new attributes. Also for a type that already exists, a new version can have a new index.
        modelService.refresh(itemType);
        easyIndexService.createIndexes(type);
        if (LOG.isDebugEnabled()) {
            LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(itemTypeCode));
        }
        LOG.debug("Non existing attribute descriptors (if any) for composedTypeCode '{}' created ...", itemTypeCode);

        return itemType;
    }

    /**
     * Only the node that creates a type knows its table at once. Without this, all other nodes can't save items of the type
     * before their next start.
     */
    private void learnTable(final ItemType type) {
        if (type.getDeployment() == null || easyTypePersistenceService.isTableKnown(type.getCode())) {
            return;
        }
        final Short deploymentTypeCode = getDeploymentTypeCode(type);
        LOG.info("The table of type '{}' was created by another node, reading its deployment.", type.getCode());
        easyTypePersistenceService.updatePersistenceInfo(type.getCode(), deploymentTypeCode);
    }

    public void createAttributes(ItemType type) {
        if (CollectionUtils.isNotEmpty(type.getAttributes())) {
            final List<Column> columns = new ArrayList<>();
            final List<Column> localizedColumns = new ArrayList<>();
            type.getAttributes().forEach(attribute -> this.createAttribute(type.getCode(), attribute, columns, localizedColumns));
            if (!(columns.isEmpty() && localizedColumns.isEmpty())) {
                final Database liveSchema = easyPersistenceUtil.getPlatform().readModelFromDatabase(null);
                getTables(type.getCode()).forEach(tables -> addColumns(tables,
                        withoutExisting(liveSchema, tables.items(), columns),
                        withoutExisting(liveSchema, tables.localized(), localizedColumns)));
            }
        }
    }

    /**
     * The table of the type and those of its sub types. An abstract type such as AbstractOrderEntry has no table itself,
     * and a sub type can have its own one. The items of all of them have the new attribute.
     */
    private Set<ItemTables> getTables(final String typeCode) {
        final ComposedTypeModel composedType = typeService.getComposedTypeForCode(typeCode);
        final Stream<String> subTypeCodes = composedType.getAllSubTypes().stream().map(ComposedTypeModel::getCode);
        return Stream.concat(Stream.of(typeCode), subTypeCodes)
                .map(this::getPersistenceInfo)
                .filter(info -> info.getItemTableName() != null)
                .map(info -> new ItemTables(info.getItemTableName(), info.getTableName(true)))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    protected TypeInfoMap getPersistenceInfo(final String typeCode) {
        return Registry.getPersistenceManager().getPersistenceInfo(typeCode);
    }

    private static List<Column> withoutExisting(final Database liveSchema, final String tableName, final List<Column> columns) {
        final Table table = liveSchema.findTable(tableName, false);
        return columns.stream().filter(column -> table == null || table.findColumn(column.getName(), false) == null).toList();
    }

    private void addColumns(final ItemTables tables, final List<Column> columns, final List<Column> localizedColumns) {
        if (columns.isEmpty() && localizedColumns.isEmpty()) {
            return;
        }
        final String alterTableSQL = easySQLGenerator.generateDDLForAttribute(tables.items(), tables.localized(), columns, localizedColumns);
        LOG.debug("Alter table SQL for adding columns is: {}", alterTableSQL);
        if (StringUtils.isNotEmpty(alterTableSQL)) {
            LOG.debug("Adding columns to table '{}'...", tables.items());
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(alterTableSQL));
            LOG.debug("Added columns to table '{}'...", tables.items());
        }
    }

    private record ItemTables(String items, String localized) {
    }

    protected void applyCatalogSettings(ItemType type, ComposedTypeModel itemType) {
        if (StringUtils.isNotEmpty(type.getCatalogVersionAttributeQualifier())) {
            try {
                AttributeDescriptorModel cvAttr = typeService.getAttributeDescriptor(type.getCode(), type.getCatalogVersionAttributeQualifier());
                itemType.setCatalogVersionAttribute(cvAttr);
                modelService.save(itemType);
            } catch (UnknownIdentifierException e) {
                LOG.warn("catalogVersionAttributeQualifier '{}' not found on type '{}', skipping.", type.getCatalogVersionAttributeQualifier(), type.getCode());
            }
        }
        if (StringUtils.isNotEmpty(type.getUniqueKeyAttributeQualifier())) {
            try {
                AttributeDescriptorModel ukAttr = typeService.getAttributeDescriptor(type.getCode(), type.getUniqueKeyAttributeQualifier());
                itemType.setUniqueKeyAttributes(Collections.singletonList(ukAttr));
                modelService.save(itemType);
            } catch (UnknownIdentifierException e) {
                LOG.warn("uniqueKeyAttributeQualifier '{}' not found on type '{}', skipping.", type.getUniqueKeyAttributeQualifier(), type.getCode());
            }
        }
    }

    protected void createAttribute(String itemTypeCode, AttributeType attribute, List<Column> columns, List<Column> localizedColumns) {

        final String qualifier = attribute.getQualifier();

        try {

            var descriptor = typeService.getAttributeDescriptor(itemTypeCode, qualifier);
            LOG.info("An attribute with qualifier '{}' for item composedTypeCode '{}' already exists, ignoring creation...", qualifier, itemTypeCode);

            if (attribute.isRedeclare() && hasChanged(attribute.getModifiers(), new AttributeModifierDTO(descriptor.getModifiers()))) {
                setModifiers(attribute, descriptor);
                modelService.save(descriptor);
            }
            updateHandler(itemTypeCode, attribute, descriptor);

        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing attribute with qualifier '{}' for item composedTypeCode '{}' found, creating new...", qualifier, itemTypeCode);
            AttributeDescriptorModel attributeDescriptor = modelService.create(AttributeDescriptorModel.class);
            attributeDescriptor.setQualifier(qualifier);
            attributeDescriptor.setEnclosingType(typeService.getComposedTypeForCode(itemTypeCode));
            attributeDescriptor.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            attributeDescriptor.setAttributeType(typeService.getTypeForCode(attribute.getType()));

            this.updateAttributeNameAndDescription(attribute, attributeDescriptor);

            final String persistenceType;

            persistenceType = setPersistenceInfoForAttribute(itemTypeCode, attribute, attributeDescriptor);

            setModifiers(attribute, attributeDescriptor);

            if (attribute.getPersistence() != null && StringUtils.isNotEmpty(attribute.getPersistence().getColumn())) {
                attributeDescriptor.setDatabaseColumn(attribute.getPersistence().getColumn());
            }

            modelService.save(attributeDescriptor);
            if (EasytypeConstants.PERSISTENCE_TYPE_PROPERTY.equals(persistenceType)) {
                addColumnForAttribute(attributeDescriptor, attribute.getPersistence() != null ? attribute.getPersistence().getColumnType() : null, columns, localizedColumns);
            }

            LOG.info("Attribute with qualifier '{}' created for item composedTypeCode '{}'...", qualifier, itemTypeCode);

        }

    }

    /**
     * A new version of an extension can use another bean as the handler. With the old one, no item of the type could be
     * created after the next restart.
     */
    private void updateHandler(final String itemTypeCode, final AttributeType attribute, final AttributeDescriptorModel descriptor) {
        final String oldHandler = descriptor.getAttributeHandler();
        final String handler = attribute.getPersistence() == null ? null : attribute.getPersistence().getAttributeHandler();
        if (StringUtils.isAnyEmpty(oldHandler, handler) || oldHandler.equals(handler) || !EasytypeConstants.EXTENSIONNAME.equals(descriptor.getExtensionName())) {
            return;
        }
        descriptor.setAttributeHandler(handler);
        modelService.save(descriptor);
        LOG.info("The dynamic attribute '{}.{}' has the handler '{}' now, it was '{}'.", itemTypeCode, attribute.getQualifier(), handler, oldHandler);
    }

    private boolean hasChanged(ModifiersType modifiers, AttributeModifierDTO existingModifiers) {
        return modifiers.getOptional() != existingModifiers.isOptional() || modifiers.getInitial() != existingModifiers.isInitial() || modifiers.getPartof() != existingModifiers.isPartOf();
    }

    private static void setModifiers(AttributeType attribute, AttributeDescriptorModel descriptor) {
        ModifiersType modifiers = attribute.getModifiers();
        descriptor.setUnique(BooleanUtils.isTrue(modifiers.getUnique()));
        descriptor.setInitial(BooleanUtils.isTrue(modifiers.getInitial()));
        descriptor.setOptional(BooleanUtils.isNotFalse(modifiers.getOptional()));
        descriptor.setWritable(BooleanUtils.isNotFalse(modifiers.getWrite()));
        descriptor.setPartOf(BooleanUtils.isTrue(modifiers.getPartof()));
        descriptor.setEncrypted(BooleanUtils.isTrue(modifiers.getEncrypted()));
        // autocreate and generate are independent of writability; both default to true
        // so that the attribute column is created and accessors are generated even for read-only attributes.
        descriptor.setAutocreate(true);
        descriptor.setGenerate(true);
    }

    private String setPersistenceInfoForAttribute(String itemTypeCode, AttributeType attribute, AttributeDescriptorModel attributeDescriptor) {
        final String persistenceType;
        if (null == attribute.getPersistence()) {
            persistenceType = EasytypeConstants.PERSISTENCE_TYPE_PROPERTY;
            attributeDescriptor.setProperty(true);
        } else {
            persistenceType = attribute.getPersistence().getType();
            if (EasytypeConstants.PERSISTENCE_TYPE_PROPERTY.equals(persistenceType)) {
                attributeDescriptor.setProperty(true);
                String column = attribute.getPersistence().getColumn();
                if (null != column) {
                    attributeDescriptor.setDatabaseColumn(column);
                }
            } else if (EasytypeConstants.PERSISTENCE_TYPE_DYNAMIC.equals(persistenceType)) {
                attributeDescriptor.setProperty(false);
                attributeDescriptor.setAttributeHandler(attribute.getPersistence().getAttributeHandler());
            } else {
                throw new UnsupportedOperationException(String.format("Attribute [%s.%s] should either be a persistent property or a dynamic attribute.", itemTypeCode, attribute.getQualifier()));
            }
        }
        return persistenceType;
    }

    @Override
    protected void updatePackageAndSuperName(Map<String, String> valuesMap) {
        valuesMap.put(EasySQLGenerator.PACKAGENAME, EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);
        valuesMap.put(EasySQLGenerator.SUPERNAME, EasytypeConstants.GENERIC_ITEM_PERSISTENCE_CLASS);
    }

    @Override
    protected String prepareDDLForType(ItemType type, String deploymentTypeCode) {
        DeploymentType deployment = type.getDeployment();
        return easySQLGenerator.generateDDLForType(deployment.getTable(), deploymentTypeCode, type.getSuperType() == null ?
                GENERIC_ITEM :
                type.getSuperType(), deployment.getPropstable(), true);

    }

    @Override
    protected void updateJNDIName(Map<String, String> valuesMap, String typeCode) {
        valuesMap.put("ItemJNDIName", easyTypePersistenceService.getItemJNDIName(typeCode));
    }

    /**
     * Sets easy index service.
     *
     * @param easyIndexService the easy index service
     */
    public void setEasyIndexService(final EasyIndexService easyIndexService) {
        this.easyIndexService = easyIndexService;
    }

}

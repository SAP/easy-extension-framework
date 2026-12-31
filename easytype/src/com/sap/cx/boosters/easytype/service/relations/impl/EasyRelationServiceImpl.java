/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.AbstractPersistentEasyTypeService;
import com.sap.cx.boosters.easytype.service.relations.EasyOneToManyTypeService;
import com.sap.cx.boosters.easytype.service.relations.EasyRelationAccessRegistry;
import com.sap.cx.boosters.easytype.service.relations.EasyRelationService;
import com.sap.cx.boosters.easytype.service.relations.OneToManyRelation;
import de.hybris.platform.core.enums.TypeOfCollectionEnum;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.link.LinkModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.RelationDescriptorModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.AbstractItemModel;
import groovy.lang.GroovyObject;
import javassist.CannotCompileException;
import javassist.NotFoundException;
import org.apache.ddlutils.model.Column;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class EasyRelationServiceImpl extends AbstractPersistentEasyTypeService<Relation, RelationMetaTypeModel> implements EasyRelationService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRelationServiceImpl.class);

    private static final String MANY = "many";

    private EasyOneToManyTypeService easyOneToManyTypeService;

    private EasyRelationAccessRegistry easyRelationAccessRegistry;

    @Override
    public RelationMetaTypeModel createOrUpdate(Relation relation) throws EasyCoreException {
        if (OneToManyRelation.isOneToMany(relation) && !isRelationOfSapCommerce(relation.getCode())) {
            return createOrUpdateOneToMany(OneToManyRelation.of(relation));
        }

        RelationMetaTypeModel relationMetaType;

        try {
            relationMetaType = (RelationMetaTypeModel) typeService.getTypeForCode(relation.getCode());
        } catch (UnknownIdentifierException exception) {
            LOG.info("No existing relation found with code '{}', creating new ...", relation.getCode());
            // Validate definition
            // Throw error, if there is no deployment table for m:n relation
            if (null == relation.getSourceElement() || null == relation.getTargetElement()) {
                throw new ValidationException(String.format("[%s] must have source and target elements defined. Failed to create this relation", relation.getCode()));
            }
            String sourceCardinality = relation.getSourceElement().getCardinality();
            String targetCardinality = relation.getTargetElement().getCardinality();
            if (null == sourceCardinality || null == targetCardinality) {
                throw new ValidationException(String.format("[%s] must have source and target cardinalities defined. Failed to create this relation", relation.getCode()));
            }

            if (MANY.equals(sourceCardinality) && MANY.equals(targetCardinality)) {
                if (null == relation.getDeployment()) {
                    throw new ValidationException(String.format("[%s] must have a deployment table defined. Failed to create this relation", relation.getCode()));
                }
            } else {
                throw new UnsupportedOperationException(String.format("Unsupported relation definition for [%s]. The cardinality of each end must be one or many.", relation.getCode()));
            }
            relationMetaType = createRelationMetaType(relation);
        }

        updateModelClasses(relationMetaType);
        return relationMetaType;
    }

    private boolean isRelationOfSapCommerce(final String code) {
        try {
            return typeService.getTypeForCode(code) instanceof final RelationMetaTypeModel relation && !EasytypeConstants.EXTENSIONNAME.equals(relation.getExtensionName());
        } catch (final UnknownIdentifierException exception) {
            return false;
        }
    }

    private RelationMetaTypeModel createOrUpdateOneToMany(final OneToManyRelation relation) {
        checkType(relation, relation.one().getType());
        checkType(relation, relation.many().getType());
        refreshTypes(relation.one().getType(), relation.many().getType());
        final Optional<RelationMetaTypeModel> existing = easyOneToManyTypeService.find(relation.code());
        final RelationMetaTypeModel relationMetaType;
        if (existing.isPresent() && easyOneToManyTypeService.matches(existing.get(), relation)) {
            relationMetaType = existing.get();
        } else {
            if (existing.isPresent()) {
                LOG.info("The definition of the relation '{}' has changed, creating it again. The items stay linked.", relation.code());
                removeOneToMany(existing.get());
                refreshTypes(relation.one().getType(), relation.many().getType());
            } else if (exists(relation.code())) {
                throw new EasyExtensionTaskProcessingException(String.format("The relation '%s' can't be created, because another type has this code.", relation.code()));
            }
            LOG.info("No existing relation found with code '{}', creating new ...", relation.code());
            // First, so that no search ever finds an attribute without a column
            addMissingColumns(relation.many().getType(), getColumns(relation), List.of());
            relationMetaType = easyOneToManyTypeService.create(relation);
            updateNames(relation, relationMetaType);
            refreshTypes(relation.one().getType(), relation.many().getType());
        }
        // Each node has its own knowledge about types, also if another one has created the relation
        easyTypePersistenceService.clearComposedType(relation.many().getType());
        easyTypePersistenceService.clearComposedType(relation.one().getType());
        updateModelClasses(relationMetaType);
        easyRelationAccessRegistry.register(relation);
        return relationMetaType;
    }

    private void checkType(final OneToManyRelation relation, final String typeCode) {
        try {
            typeService.getComposedTypeForCode(typeCode);
        } catch (final UnknownIdentifierException exception) {
            throw new EasyExtensionTaskProcessingException(String.format("The relation '%s' can't be created, because the type '%s' does not exist.", relation.code(), typeCode), exception);
        }
    }

    private boolean exists(final String code) {
        try {
            return typeService.getTypeForCode(code) != null;
        } catch (final UnknownIdentifierException exception) {
            return false;
        }
    }

    private List<Column> getColumns(final OneToManyRelation relation) {
        final List<Column> columns = new ArrayList<>();
        columns.add(easyPersistenceUtil.createColumn(easyOneToManyTypeService.getForeignKeyColumn(relation),
                easyPersistenceUtil.getColumnTypeForAttributeType(typeService.getComposedTypeForCode(relation.one().getType())), true, false));
        if (relation.needsPosition()) {
            columns.add(easyPersistenceUtil.createColumn(EasyOneToManyTypeServiceImpl.getPositionColumn(relation),
                    easyPersistenceUtil.getColumnTypeForAttributeType(typeService.getTypeForCode(Integer.class.getName())), true, false));
        }
        return columns;
    }

    private void updateNames(final OneToManyRelation relation, final RelationMetaTypeModel relationMetaType) {
        // An attribute has the name of the element on the other end
        updateAttributeNameAndDescription(relation.target(), relationMetaType.getSourceAttribute());
        updateAttributeNameAndDescription(relation.source(), relationMetaType.getTargetAttribute());
        modelService.saveAll(relationMetaType.getSourceAttribute(), relationMetaType.getTargetAttribute());
    }

    @Override
    public void removeUnused(final EasyTypeDefinition installed, final EasyTypeDefinition next) {
        final Set<String> stillUsed = getOneToManyRelations(next).map(Relation::getCode).collect(Collectors.toSet());
        getOneToManyRelations(installed).filter(relation -> !stillUsed.contains(relation.getCode())).forEach(relation -> {
            // Also if another node has removed the type
            easyRelationAccessRegistry.unregister(relation.getCode());
            easyOneToManyTypeService.find(relation.getCode()).ifPresent(this::removeOneToMany);
            clearIfExists(relation.getSourceElement());
            clearIfExists(relation.getTargetElement());
        });
    }

    private static Stream<Relation> getOneToManyRelations(final EasyTypeDefinition definition) {
        return definition == null || definition.getRelations() == null ? Stream.empty() : definition.getRelations().stream().filter(OneToManyRelation::isOneToMany);
    }

    private void removeOneToMany(final RelationMetaTypeModel relationMetaType) {
        easyRelationAccessRegistry.unregister(relationMetaType.getCode());
        Stream.of(relationMetaType.getSourceAttribute(), relationMetaType.getTargetAttribute()).filter(Objects::nonNull)
                .forEach(attribute -> forgetAttribute(attribute.getEnclosingType(), attribute.getQualifier()));
        easyOneToManyTypeService.remove(relationMetaType);
    }

    private void clearIfExists(final ElementType element) {
        if (element != null && element.getType() != null && exists(element.getType())) {
            refreshTypes(element.getType());
            easyTypePersistenceService.clearComposedType(element.getType());
        }
    }

    /**
     * The platform or another node changes the attributes below the models. A type that is already loaded would still have the old ones.
     */
    private void refreshTypes(final String... typeCodes) {
        Stream.of(typeCodes).distinct().map(typeService::getComposedTypeForCode)
                .flatMap(type -> Stream.concat(Stream.of(type), type.getAllSubTypes().stream())).distinct().toList().forEach(modelService::refresh);
    }

    private void updateModelClasses(final RelationMetaTypeModel relationMetaType) {
        try {
            ItemType sourceItem = this.getItemAndAttributes(relationMetaType.getSourceAttribute());
            this.updateExistingItemType(sourceItem, relationMetaType.getSourceAttribute().getEnclosingType());
            ItemType targetItem = this.getItemAndAttributes(relationMetaType.getTargetAttribute());
            this.updateExistingItemType(targetItem, relationMetaType.getTargetAttribute().getEnclosingType());
        } catch (NotFoundException | CannotCompileException e) {
            throw new EasyExtensionTaskProcessingException(e.getMessage(), e);
        }
    }

    private ItemType getItemAndAttributes(RelationDescriptorModel descriptor) {
        ItemType item = new ItemType();
        item.setCode(descriptor.getEnclosingType().getCode());

        AttributeType attribute = new AttributeType();
        attribute.setQualifier(descriptor.getQualifier());

        if (descriptor.getAttributeType() instanceof CollectionTypeModel collection) {
            attribute.setTypeClass(getTypeForCollection(collection));
        } else {
            final Class<? extends AbstractItemModel> modelClass = getInitialClassModel(descriptor.getAttributeType().getCode());
            // A class in Groovy is compiled again with each installation, and a new item could not be cast to the old one
            attribute.setTypeClass((modelClass == null || GroovyObject.class.isAssignableFrom(modelClass) ? ItemModel.class : modelClass).getName());
        }

        attribute.setType(descriptor.getAttributeType().getCode());

        ModifiersType modifiers = new ModifiersType();
        modifiers.setRead(descriptor.getReadable());
        modifiers.setWrite(descriptor.getWritable());

        attribute.setModifiers(modifiers);
        item.setAttributes(Set.of(attribute));
        return item;
    }

    private static String getTypeForCollection(CollectionTypeModel collection) {
        TypeOfCollectionEnum typeOfCollection = collection.getTypeOfCollection();
        if (Objects.requireNonNull(typeOfCollection) == TypeOfCollectionEnum.SET) {
            return Set.class.getName();
        } else if (typeOfCollection == TypeOfCollectionEnum.LIST) {
            return List.class.getName();
        } else {
            return Collection.class.getName();
        }
    }

    private RelationMetaTypeModel createRelationMetaType(Relation relation) throws EasyCoreException {
        RelationMetaTypeModel relationMetaType = modelService.create(RelationMetaTypeModel.class);

        relationMetaType.setCode(relation.getCode());
        super.updateNameAndDescription(relation, relationMetaType, relation.getCode());
        relationMetaType.setLocalized(relation.isLocalized());
        relationMetaType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
        relationMetaType.setCatalogItemType(false);
        relationMetaType.setSingleton(false);
        relationMetaType.setGenerate(true);

        relationMetaType.setSourceTypeRole(relation.getSourceElement().getQualifier());
        relationMetaType.setSourceType(getTypeForElement(relation.getSourceElement()));

        relationMetaType.setTargetTypeRole(relation.getTargetElement().getQualifier());
        relationMetaType.setTargetType(getTypeForElement(relation.getTargetElement()));

        final Short deploymentTypeCode = getDeploymentTypeCode(relation);
        createDeployment(relation, deploymentTypeCode.toString());
        modelService.save(relationMetaType);
        modelService.refresh(relationMetaType);
        associateTypeCodeAndTable(relation.getCode(), deploymentTypeCode.toString());
        easyTypePersistenceService.updatePersistenceInfo(relation.getCode(), deploymentTypeCode);

        easyTypesRegistry.registerEasyType(relation.getSourceElement().getType());
        easyTypesRegistry.registerEasyType(relation.getTargetElement().getType());

        RelationDescriptorModel sourceAttribute = relationMetaType.getSourceAttribute();
        this.updateAttributeNameAndDescription(relation.getSourceElement(), sourceAttribute);
        RelationDescriptorModel targetAttribute = relationMetaType.getTargetAttribute();
        this.updateAttributeNameAndDescription(relation.getTargetElement(), targetAttribute);

        return relationMetaType;
    }

    @Override
    protected void updateJNDIName(Map<String, String> valuesMap, String typeCode) {
        valuesMap.put("ItemJNDIName", easyTypePersistenceService.getRelationJNDIName(typeCode));
    }

    @Override
    protected void updatePackageAndSuperName(Map<String, String> valuesMap) {
        valuesMap.put(EasySQLGenerator.PACKAGENAME, EasytypeConstants.LINK_PERSISTENCE_PACKAGE);
        valuesMap.put(EasySQLGenerator.SUPERNAME, EasytypeConstants.LINK_PERSISTENCE_CLASS);
    }

    @Override
    protected String prepareDDLForType(Relation type, String deploymentTypeCode) {
        DeploymentType deployment = type.getDeployment();
        return easySQLGenerator.generateDDLForType(deployment.getTable(), deploymentTypeCode, LinkModel._TYPECODE, null, false);

    }

    private ComposedTypeModel getTypeForElement(ElementType elementType) throws EasyCoreException {
        try {
            String sourceTypeCode = elementType.getType();
            return typeService.getComposedTypeForCode(sourceTypeCode);
        } catch (UnknownIdentifierException exception) {
            throw new EasyCoreException(String.format("The type '%s' doesn't exist", elementType.getType()), exception);
        }
    }

    public void setEasyOneToManyTypeService(final EasyOneToManyTypeService easyOneToManyTypeService) {
        this.easyOneToManyTypeService = easyOneToManyTypeService;
    }

    public void setEasyRelationAccessRegistry(final EasyRelationAccessRegistry easyRelationAccessRegistry) {
        this.easyRelationAccessRegistry = easyRelationAccessRegistry;
    }

}

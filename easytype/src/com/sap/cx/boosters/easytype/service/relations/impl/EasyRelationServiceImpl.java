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
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.AbstractPersistentEasyTypeService;
import de.hybris.platform.core.enums.TypeOfCollectionEnum;
import de.hybris.platform.core.model.link.LinkModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.RelationDescriptorModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import javassist.CannotCompileException;
import javassist.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.util.*;

public class EasyRelationServiceImpl extends AbstractPersistentEasyTypeService<Relation, RelationMetaTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRelationServiceImpl.class);

    private static final String MANY = "many";

    @Override
    public RelationMetaTypeModel createOrUpdate(Relation relation) throws EasyCoreException {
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
                throw new UnsupportedOperationException(String.format("Unsupported relation definition for [%s]. Only Many-Many relations are supported.", relation.getCode()));
            }
            // Throw error, if source and target both have cardinality one
            relationMetaType = createRelationMetaType(relation);
        }

        // Update existing model classes
        try {
            ItemType sourceItem = this.getItemAndAttributes(relationMetaType.getSourceAttribute());
            this.updateExistingItemType(sourceItem, relationMetaType.getSourceAttribute().getEnclosingType());
            ItemType targetItem = this.getItemAndAttributes(relationMetaType.getTargetAttribute());
            this.updateExistingItemType(targetItem, relationMetaType.getTargetAttribute().getEnclosingType());
        } catch (NotFoundException | CannotCompileException e) {
            throw new EasyExtensionTaskProcessingException(e.getMessage(), e);
        }

        return relationMetaType;
    }

    private ItemType getItemAndAttributes(RelationDescriptorModel descriptor) {
        ItemType item = new ItemType();
        item.setCode(descriptor.getEnclosingType().getCode());

        AttributeType attribute = new AttributeType();
        attribute.setQualifier(descriptor.getQualifier());

        if (descriptor.getAttributeType() instanceof CollectionTypeModel collection) {
            attribute.setTypeClass(getTypeForCollection(collection));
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

}

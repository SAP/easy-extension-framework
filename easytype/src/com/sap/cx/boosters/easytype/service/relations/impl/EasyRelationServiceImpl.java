/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.AbstractEasyTypeService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.enums.RelationEndCardinalityEnum;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.jalo.type.RelationDescriptor;
import de.hybris.platform.jalo.type.TypeManager;
import de.hybris.platform.servicelayer.exceptions.SystemException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.apache.commons.lang.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.validation.ValidationException;
import java.util.ArrayList;
import java.util.List;

import static de.hybris.platform.jalo.type.AttributeDescriptor.*;

public class EasyRelationServiceImpl extends AbstractEasyTypeService<Relation, RelationMetaTypeModel> {

    private static final String MANY = "many";

    private static final String ONE = "one";

    private static final Logger LOG = LoggerFactory.getLogger(EasyRelationServiceImpl.class);

    @Override
    public RelationMetaTypeModel createOrUpdate(Relation relation) {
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

        if (MANY.equals(sourceCardinality) && MANY.equals(targetCardinality) && null == relation.getDeployment()) {
            throw new ValidationException(String.format("[%s] must have a deployment table defined. Failed to create this relation", relation.getCode()));
        }
        // Throw error, if source and target both have cardinality one
        if (ONE.equals(sourceCardinality) && ONE.equals(targetCardinality)) {
            throw new ValidationException(String.format("Invalid relation definition for [%s]. Both source and target elements cannot have cardinality [one]. Failed to create this relation", relation.getCode()));
        }

        // Create RelationMetaType (All cases)
        return createRelationMetaType(relation);
    }


    private void createTable(Relation relation) {
        if (MANY.equals(relation.getSourceElement().getCardinality()) && MANY.equals(relation.getTargetElement().getCardinality())) {
            relation.setSuperType("de.hybris.platform.persistence.link.Link");
            this.createDeployment(relation);
        } else {
            LOG.debug("No table creation required for 1:n or m:1 relations");
        }

    }

    private RelationMetaTypeModel createRelationMetaType(Relation relation) {
        RelationMetaTypeModel relationMetaType;
        try {
            relationMetaType = (RelationMetaTypeModel) typeService.getTypeForCode(relation.getCode());
            LOG.info("A relation with code '{}' already exists, ignoring creation...", relation.getCode());
        } catch (UnknownIdentifierException exception) {
            try {
                LOG.info("No existing Item type found with code '{}', creating new ...", relation.getCode());
                // Create ydeployments entry (for m:n relations only)
                // Create Table (for m:n relations only)

                this.createTable(relation);

                var typeManager = TypeManager.getInstance();
                String sourceElementTypeCode = relation.getSourceElement().getType();
                String targetElementTypeCode = relation.getTargetElement().getType();

                String sourceQualifier = relation.getSourceElement().getQualifier();
                String targetQualifier = relation.getTargetElement().getQualifier();

                int sourceModifiers = getModifiersValue(relation.getSourceElement());
                int targetModifiers = getModifiersValue(relation.getTargetElement());

                // Create Source Relation Descriptor
                RelationDescriptor sourceDescriptor = typeManager.createRelationAttribute(null, relation.getCode(), typeManager.getComposedType(targetElementTypeCode), sourceQualifier, typeManager.getComposedType(sourceElementTypeCode), sourceModifiers, relation.isLocalized());
                // Create Target Relation Descriptor
                RelationDescriptor targetDescriptor = typeManager.createRelationAttribute(null, relation.getCode(), typeManager.getComposedType(sourceElementTypeCode), targetQualifier, typeManager.getComposedType(targetElementTypeCode), targetModifiers, relation.isLocalized());
                // Create Relation
                typeManager.createRelationType(relation.getCode(), relation.isLocalized(), sourceDescriptor, targetDescriptor);

                relationMetaType = (RelationMetaTypeModel) typeService.getTypeForCode(relation.getCode());
                relationMetaType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
                relationMetaType.setAutocreate(true);
                relationMetaType.setGenerate(true);

                modelService.save(relationMetaType);
                modelService.refresh(relationMetaType);
                updateTablesForRelation(relationMetaType);
                updatePersistenceInfo(relation);
                easyTypePersistenceService.clearComposedType(relation.getCode());
                LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(relation.getCode()));
                easyTypePersistenceService.clearComposedType(sourceElementTypeCode);
                LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(sourceElementTypeCode));
                easyTypesRegistry.registerEasyType(sourceElementTypeCode);
                easyTypePersistenceService.clearComposedType(targetElementTypeCode);
                LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(targetElementTypeCode));
                easyTypesRegistry.registerEasyType(targetElementTypeCode);
            } catch (Exception ex) {
                throw new SystemException(ex);
            }
        }
        return relationMetaType;
    }

    private void updateTablesForRelation(RelationMetaTypeModel relation) {
        AttributeDescriptorModel attribute = null;

        if (relation.getSourceTypeCardinality() == RelationEndCardinalityEnum.ONE) {
            attribute = relation.getSourceAttribute();
        }

        if (relation.getTargetTypeCardinality() == RelationEndCardinalityEnum.ONE) {
            attribute = relation.getTargetAttribute();
        }

        if (attribute != null) {
            List<Column> columns = new ArrayList<>();
            List<Column> localizedColumns = new ArrayList<>();
            addColumnForAttribute(attribute, columns, localizedColumns);
            addColumns(attribute.getEnclosingType().getCode(), columns, localizedColumns);
        }
    }

    private int getModifiersValue(ElementType element) {
        int modifiers = READ_FLAG + WRITE_FLAG + OPTIONAL_FLAG + SEARCH_FLAG + REMOVE_FLAG;
        ModifiersType elementModifiers = element.getModifiers();
        if (elementModifiers != null) {
            if (BooleanUtils.isFalse(elementModifiers.getRead())) {
                modifiers -= READ_FLAG;
            }
            if (BooleanUtils.isFalse(elementModifiers.getWrite())) {
                modifiers -= WRITE_FLAG;
            }
            if (BooleanUtils.isTrue(elementModifiers.getInitial())) {
                modifiers += INITIAL_FLAG;
            }
            if (BooleanUtils.isTrue(elementModifiers.getPartof())) {
                modifiers += PARTOF_FLAG;
            }
            if (BooleanUtils.isFalse(elementModifiers.getOptional())) {
                modifiers -= OPTIONAL_FLAG;
            }
            if (BooleanUtils.isFalse(elementModifiers.getSearch())) {
                modifiers -= SEARCH_FLAG;
            }
            if (BooleanUtils.isFalse(elementModifiers.getRemovable())) {
                modifiers -= REMOVE_FLAG;
            }
            if (BooleanUtils.isTrue(elementModifiers.getUnique())) {
                modifiers += REMOVE_FLAG;
            }
            if (BooleanUtils.isTrue(elementModifiers.getEncrypted())) {
                modifiers += ENCRYPTED_FLAG;
            }
            if ("one".equals(element.getCardinality())) {
                modifiers += PROPERTY_FLAG;
            }
        }
        return modifiers;
    }

}

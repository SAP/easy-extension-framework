/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.platform.core.enums.RelationEndCardinalityEnum;
import de.hybris.platform.core.model.link.LinkModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.RelationDescriptorModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.jalo.link.Link;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang.BooleanUtils;
import org.apache.commons.lang.StringUtils;
import org.json.simple.JSONArray;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.validation.ValidationException;
import java.util.ArrayList;
import java.util.List;

public class EasyRelationServiceImpl implements EasyTypeService<Relation, RelationMetaTypeModel> {

    private static final String MANY = "many";

    private static final String ONE = "one";

    private static final Logger LOG = LoggerFactory.getLogger(EasyRelationServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private EasyTypeService<Collection, CollectionTypeModel> easyCollectionService;

    @Override
    public RelationMetaTypeModel createOrUpdate(Relation relation) {
        // Validate definition
        // Throw error, if there is no deployment table for m:n relation
        String sourceCardinality = relation.getSourceElement().getCardinality();
        String targetCardinality = relation.getTargetElement().getCardinality();
        if (MANY.equals(sourceCardinality) && MANY.equals(targetCardinality)) {
            throw new ValidationException(String.format("[%s] must have a deployment table defined. Failed to create this relation", relation.getCode()));
        }
        // Throw error, if source and target both have cardinality one
        if (ONE.equals(sourceCardinality) && ONE.equals(targetCardinality)) {
            throw new ValidationException(String.format("Invalid relation definition for [%s]. Both source and target elements cannot have cardinality [one]. Failed to create this relation", relation.getCode()));
        }

        // Create RelationMetaType (All cases)
        return createRelationMetaType(relation);
        // Create Relation Feature Types (Collections) - All cases where cardinality is many

        // Create Table (for m:n relations only)

        // Create column(s)
        // 1. For m:n relation: qualifier, sourcepk, targetpk,sequencenumber,rsequencenumber,aclts,propts in relation table
        // 2. For m:1: create column in table of source type's table with name p_(lowercase of target's qualifier)
        // 3. For 1:n: create column in table of target type's table with name p_(lowercase of source's qualifier)
    }

    private RelationMetaTypeModel createRelationMetaType(Relation relation) {
        RelationMetaTypeModel relationMetaTypeToReturn;
        try {
            relationMetaTypeToReturn = (RelationMetaTypeModel) typeService.getTypeForCode(relation.getCode());
            LOG.info("A relation with code '{}' already exists, ignoring creation...", relation.getCode());
        } catch (UnknownIdentifierException exception) {
            LOG.info("No existing Item type found with code '{}', creating new ...", relation.getCode());
            RelationMetaTypeModel relationMetaType = modelService.create(RelationMetaTypeModel.class);
            relationMetaType.setCode(relation.getCode());
            relationMetaType.setName(relation.getCode());
            relationMetaType.setDescription(relation.getCode());
            relationMetaType.setAutocreate(false);
            relationMetaType.setJaloonly(false);
            relationMetaType.setSuperType(typeService.getComposedTypeForCode(LinkModel._TYPECODE));
            relationMetaType.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            relationMetaType.setLocalized(relation.isLocalized());
            relationMetaType.setJaloclass(Link.class);
            relationMetaType.setSingleton(false);

            relationMetaType.setSourceType(typeService.getComposedTypeForCode(relation.getSourceElement().getType()));
            relationMetaType.setSourceTypeCardinality(RelationEndCardinalityEnum.valueOf(relation.getSourceElement().getCardinality()));
            relationMetaType.setSourceNavigable(BooleanUtils.isNotFalse(relation.getSourceElement().getNavigable()));

            // Create Relation Descriptor for Source
            if (BooleanUtils.isNotFalse(relation.getTargetElement().getNavigable())) {
                relationMetaType.setSourceAttribute(createRelationDescriptor(relation, true));
                relationMetaType.setSourceTypeRole(relation.getSourceElement().getQualifier());
            }

            relationMetaType.setTargetType(typeService.getComposedTypeForCode(relation.getTargetElement().getType()));
            relationMetaType.setTargetTypeCardinality(RelationEndCardinalityEnum.valueOf(relation.getTargetElement().getCardinality()));
            relationMetaType.setTargetNavigable(BooleanUtils.isNotFalse(relation.getTargetElement().getNavigable()));

            // Create Relation Descriptor for Target
            if (BooleanUtils.isNotFalse(relation.getSourceElement().getNavigable())) {
                relationMetaType.setTargetAttribute(createRelationDescriptor(relation, false));
                relationMetaType.setTargetTypeRole(relation.getTargetElement().getQualifier());
            }
            relationMetaTypeToReturn = relationMetaType;
        }
        return relationMetaTypeToReturn;
    }

    private RelationDescriptorModel createRelationDescriptor(Relation relation, boolean forSource) {

        RelationDescriptorModel descriptor = modelService.create(RelationDescriptorModel.class);
        ElementType element;
        if (forSource) {
            element = relation.getTargetElement();
        } else {
            element = relation.getSourceElement();
        }
        descriptor.setOwner(typeService.getComposedTypeForCode(element.getType()));
        descriptor.setAutocreate(true);
        descriptor.setExtensionName(EasytypeConstants.EXTENSIONNAME);
        descriptor.setName(element.getQualifier());

        if("many".equals(element.getCardinality())) {
            Collection relationFeatureTypeDefinition = new Collection();
            String collectionCode = String.format("%s%sColl", relation.getCode(), element.getQualifier());
            relationFeatureTypeDefinition.setCode(collectionCode);
            relationFeatureTypeDefinition.setElementType(element.getType());
            relationFeatureTypeDefinition.setTypeOfCollection(element.getCollectiontype());
            easyCollectionService.createOrUpdate(relationFeatureTypeDefinition);
            descriptor.setAttributeType(typeService.getTypeForCode(collectionCode));
        }else{
            descriptor.setAttributeType(typeService.getTypeForCode(element.getType()));
            descriptor.setDatabaseColumn(String.format("p_%s", StringUtils.lowerCase(element.getQualifier())));
        }
        modelService.save(descriptor);


        // 1. Cardinality one: Define Persistence Class: de.hybris.platform.util.ItemPropertyValue, and Database Column name: p_(lower case of qualifier)
        // 2. Cardinality many: No Persistence class and no database column name
        return null;
    }


    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }


    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public void setEasyCollectionService(EasyTypeService<Collection, CollectionTypeModel> easyCollectionService) {
        this.easyCollectionService = easyCollectionService;
    }
}

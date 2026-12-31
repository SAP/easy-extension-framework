/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations;

import de.hybris.platform.core.model.type.RelationMetaTypeModel;

import java.util.Optional;

/**
 * Creates and removes the types of one-to-many relations. {@link de.hybris.platform.servicelayer.model.ModelService} can only
 * create those of many-to-many relations.
 */
public interface EasyOneToManyTypeService {

    /**
     * @param code the code of a relation
     * @return the one-to-many relation of an easy extension with this code, if there is one
     */
    Optional<RelationMetaTypeModel> find(String code);

    /**
     * @param relationType the type of a one-to-many relation
     * @param relation     a definition
     * @return whether the type is as the definition describes it
     */
    boolean matches(RelationMetaTypeModel relationType, OneToManyRelation relation);

    /**
     * Creates the relation with its attributes. The columns must exist. An attribute of an easy extension that has the
     * qualifier and the type of the foreign key becomes a part of the relation and keeps its values.
     *
     * @param relation the definition of a relation that does not exist
     * @return the type of the relation
     */
    RelationMetaTypeModel create(OneToManyRelation relation);

    /**
     * Removes the relation with its attributes. The columns and their values stay.
     *
     * @param relationType the type of a one-to-many relation of an easy extension
     */
    void remove(RelationMetaTypeModel relationType);

    /**
     * @param relation the definition of a relation
     * @return the column in which the foreign key is stored, or will be stored
     */
    String getForeignKeyColumn(OneToManyRelation relation);
}

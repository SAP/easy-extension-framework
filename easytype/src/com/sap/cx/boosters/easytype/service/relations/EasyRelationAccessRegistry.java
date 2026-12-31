/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations;

/**
 * Knows on this node how the attributes of one-to-many relations are read and written. SAP Commerce generates code for this,
 * which easy types do not have. Without it, the platform would ignore the order and the condition of a relation.
 */
public interface EasyRelationAccessRegistry {

    /**
     * Registers an existing relation, or replaces its old definition.
     *
     * @param relation the relation
     */
    void register(OneToManyRelation relation);

    /**
     * @param relationCode the code of a relation that is removed, it does not need to be registered
     */
    void unregister(String relationCode);

    /**
     * Applies all registered relations again, also to sub types that are new.
     */
    void refresh();
}

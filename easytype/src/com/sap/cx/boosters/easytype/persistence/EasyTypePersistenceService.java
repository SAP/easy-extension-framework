/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence;

import java.util.Map;

/**
 * The interface Easy type persistence service.
 */
public interface EasyTypePersistenceService {

    /**
     * Update persistence info.
     *
     * @param typeCode       the type code
     * @param deploymentTypeCode the deployment type code.
     */
    void updatePersistenceInfo(String typeCode, Short deploymentTypeCode);

    /**
     * Tells if this node knows the table of a type.
     *
     * @param typeCode the code of an existing type
     * @return false if the type was created by another node after this one has started
     */
    boolean isTableKnown(String typeCode);

    /**
     * Clear composed type.
     *
     * @param typeCode the type code
     */
    void clearComposedType(String typeCode);

    /**
     * Lets this node read the table and columns of a type and of its sub types again.
     *
     * @param typeCode the code of the type
     */
    void clearComposedTypeOnThisNode(String typeCode);

    /**
     * @param typeCode item type code
     * @return the itemJNDIName for an easy type code
     */
    String getItemJNDIName(String typeCode);

    String getRelationJNDIName(String typeCode);

    /**
     * @param typeCode item type code
     * @return the deployment type code for typeCode if already deployed or the next available deployment
     * type code
     */
    short getDeploymentTypeCode(String typeCode);

    /**
     * @return the type codes of all types in the database, each with the JNDI name of its type
     */
    Map<Integer, String> getUsedTypeCodes();
}

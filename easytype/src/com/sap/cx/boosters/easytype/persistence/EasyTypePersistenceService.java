/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence;

/**
 * The interface Easy type persistence service.
 */
public interface EasyTypePersistenceService {

    /**
     * Update persistence info.
     *
     * @param typeCode       the type code
     * @param deploymentCode the deployment code
     */
    void updatePersistenceInfo(String typeCode, int deploymentCode);

    /**
     * Clear composed type.
     *
     * @param typeCode the type code
     */
    void clearComposedType(String typeCode);
}

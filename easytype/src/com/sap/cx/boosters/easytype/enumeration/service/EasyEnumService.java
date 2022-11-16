/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.enumeration.service;

/**
 * The interface Easy enum service.
 */
public interface EasyEnumService {

    /**
     * Create enum type.
     *
     * @param object the object
     */
    void createOrUpdate(Object object);

    /**
     * Create enum value.
     *
     * @param enumTypeCode the enum type code
     * @param object       the object
     */
    void createEnumValue(String enumTypeCode, Object object);
}

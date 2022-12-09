/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service;

import org.json.simple.JSONObject;

/**
 * The interface Easy item type service.
 */
public interface EasyTypeService {
    /**
     * Create or update.
     *
     * @param object the object
     */
    void createOrUpdate(Object object);
}

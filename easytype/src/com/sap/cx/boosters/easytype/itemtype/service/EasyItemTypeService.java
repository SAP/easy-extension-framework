/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.itemtype.service;

import org.json.simple.JSONObject;

/**
 * The interface Easy item type service.
 */
public interface EasyItemTypeService {
    /**
     * Create or update.
     *
     * @param object the object
     */
    void createOrUpdate(Object object);

    /**
     * Prepare y deployment sql string.
     *
     * @param itemTypeJSON the item type json
     *
     * @return the string
     */
    String prepareYDeploymentSQL(JSONObject itemTypeJSON);
}

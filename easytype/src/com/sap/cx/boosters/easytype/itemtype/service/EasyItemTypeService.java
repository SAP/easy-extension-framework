/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.itemtype.service;

import org.json.simple.JSONObject;

public interface EasyItemTypeService {
    void createOrUpdate(Object object);

    String prepareYDeploymentSQL(JSONObject itemTypeJSON);
}

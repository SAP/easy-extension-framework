/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;

public class EasyRestAuthenticationDetails {

    private final EasyRestModel easyRestModel;

    public EasyRestAuthenticationDetails(EasyRestModel easyRestModel) {
        this.easyRestModel = easyRestModel;
    }

    public EasyRestModel getEasyRestModel() {
        return easyRestModel;
    }
}

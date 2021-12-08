package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;

public class EasyrestAuthenticationDetails {

    private EasyRestModel easyRestModel;

    public EasyrestAuthenticationDetails(EasyRestModel easyRestModel) {
        this.easyRestModel = easyRestModel;
    }
}

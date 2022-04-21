package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;

public class EasyRestAuthenticationDetails {

    private EasyRestModel easyRestModel;

    public EasyRestAuthenticationDetails(EasyRestModel easyRestModel) {
        this.easyRestModel = easyRestModel;
    }
}

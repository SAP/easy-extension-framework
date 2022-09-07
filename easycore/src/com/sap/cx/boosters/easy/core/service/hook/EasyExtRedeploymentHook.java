/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

public interface EasyExtRedeploymentHook {

    void beforeDeploy();

    void afterDeploy();

    void afterException(EasyCoreException exception);

}

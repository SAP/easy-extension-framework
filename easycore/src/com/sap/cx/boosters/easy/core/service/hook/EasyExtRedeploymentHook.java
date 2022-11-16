/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;

public interface EasyExtRedeploymentHook {

    void beforeDeploy(RepositoryModel repository, String deploymentId, String globalDeploymentId);

    void beforeExtensionDeploy(String deploymentId, EasyExtension easyExtension);

    void afterExtensionDeployed(String deploymentId, EasyExtension easyExtension);

    void afterException(String deploymentId, EasyExtension easyExtension, EasyCoreException exception);

}

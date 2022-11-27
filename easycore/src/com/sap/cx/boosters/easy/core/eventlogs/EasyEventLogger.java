/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.eventlogs;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;

public interface EasyEventLogger {

    void logEvent(String repositoryCode, String deploymentId, String globalDeploymentId);
}

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence;

import de.hybris.platform.persistence.property.internal.LoadDeploymentInfoResult;

public interface EasyTypePersistenceService {

    void updatePersistenceInfo(String typeCode, int deploymentCode);

    void clearComposedType(String typeCode);
}

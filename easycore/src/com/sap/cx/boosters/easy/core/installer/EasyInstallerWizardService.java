/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.installer;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.Map;

public interface EasyInstallerWizardService {

    Map<String, Object> getConfigurationSchema(EasyExtensionModel extension) throws EasyCoreException;

}

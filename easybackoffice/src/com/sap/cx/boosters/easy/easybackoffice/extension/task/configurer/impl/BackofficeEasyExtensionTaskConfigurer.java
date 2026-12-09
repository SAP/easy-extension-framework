/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.configurer.impl;

import com.sap.cx.boosters.easy.core.extension.task.configurer.impl.DefaultEasyExtensionTaskConfigurer;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskConfigurationException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.BackofficeEasyExtensionTaskUtil;

/**
 * Task configurer for backoffice-related easy extension tasks.
 * Rejects configuration on non-backoffice nodes (where backoffice.webroot is set to the disabled sentinel value).
 */
public class BackofficeEasyExtensionTaskConfigurer extends DefaultEasyExtensionTaskConfigurer {

    private BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil;

    @Override
    public EasyExtensionTaskModel configure(final EasyLocalEventModel event) throws EasyExtensionTaskConfigurationException {
        if (!backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()) {
            throw new EasyExtensionTaskConfigurationException("task is not applicable for non backoffice nodes");
        }
        return super.configure(event);
    }

    public void setBackofficeEasyExtensionTaskUtil(BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil) {
        this.backofficeEasyExtensionTaskUtil = backofficeEasyExtensionTaskUtil;
    }

}

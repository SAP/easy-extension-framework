/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.tasks.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helpers.EasyExtensionHelper;
import com.sap.cx.boosters.easy.core.tasks.common.EasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

public abstract class AbstractEasyExtensionTask implements EasyExtensionTask {

    protected EasyExtensionHelper easyExtensionHelper;

    @Override
    public EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        EasyExtensionTaskResult result;
        try {
            result = performTask(easyExtension, parameters);
        } catch (EasyCoreException exception) {
            result = EasyExtensionTaskResult.ERROR;
        }
        return result;
    }

    protected abstract EasyExtensionTaskResult performTask(EasyExtension extension,
                                                           EasyExtensionActionParameters params) throws EasyCoreException;

    public void setEasyExtensionHelper(EasyExtensionHelper easyExtensionHelper) {
        this.easyExtensionHelper = easyExtensionHelper;
    }
}

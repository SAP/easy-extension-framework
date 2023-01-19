/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

public abstract class AbstractEasyExtensionTask implements EasyExtensionTask {

    protected EasyCoreHelper easyCoreHelper;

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

    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}

/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

/**
 * The type Abstract easy extension task.
 */
public abstract class AbstractEasyExtensionTask implements EasyExtensionTask {

    /**
     * The Easy core helper.
     */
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

    /**
     * Perform task easy extension task result.
     *
     * @param extension the extension
     * @param params    the params
     *
     * @return the easy extension task result
     *
     * @throws EasyCoreException the easy core exception
     */
    protected abstract EasyExtensionTaskResult performTask(EasyExtension extension,
                                                           EasyExtensionActionParameters params) throws EasyCoreException;

    /**
     * Sets easy core helper.
     *
     * @param easyCoreHelper the easy core helper
     */
    public void setEasyCoreHelper(EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }
}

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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The abstract implementation of {@link EasyExtensionTask} that handles exceptions from an easy extension task
 */
public abstract class AbstractEasyExtensionTask implements EasyExtensionTask {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    /**
     * The instance of {@link EasyCoreHelper}.
     */
    protected EasyCoreHelper easyCoreHelper;

    protected Logger getLogger() {
        return logger;
    }

    @Override
    public EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        if (canHandle(parameters)) {
            EasyExtensionTaskResult result;
            try {
                result = performTask(easyExtension, parameters);
            } catch (EasyCoreException exception) {
                getLogger().error("Unexpected error!", exception);
                result = EasyExtensionTaskResult.ERROR;
            }
            return result;
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    /**
     * Performs an easy extension task.
     *
     * @param extension the extension
     * @param params    the action parameters
     * @return the easy extension task result
     * @throws EasyCoreException if an error occurs while performing the task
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

    /**
     * controls if the task should execute
     *
     * @param parameters
     * @return
     */
    protected abstract boolean canHandle(EasyExtensionActionParameters parameters);
}

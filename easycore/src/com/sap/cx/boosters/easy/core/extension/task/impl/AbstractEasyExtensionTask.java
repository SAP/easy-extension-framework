/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easy.core.event.logger.EasyEventLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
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

    private EasyEventLogger easyEventLogger;

    protected Logger getLogger() {
        return logger;
    }

    @Override
    public EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        if (canHandle(parameters)) {
            if (!parameters.isStartup()) {
                getEasyEventLogger().logStart(parameters.getLocalEventId(), getTask());
                getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("Starting task for easy extension '%s' of repository '%s'.", easyExtension.getId(), easyExtension.getRepoCode()));
            }
            EasyExtensionTaskResult result;
            try {
                result = performTask(easyExtension, parameters);
                if (!parameters.isStartup()) {
                    getEasyEventLogger().logMessage(parameters.getLocalEventId(), getTask(), String.format("Completed task for easy extension '%s' of repository '%s'.", easyExtension.getId(), easyExtension.getRepoCode()));
                    getEasyEventLogger().logEnd(parameters.getLocalEventId(), getTask());
                }
            } catch (EasyCoreException exception) {
                if (!parameters.isStartup()) {
                    getEasyEventLogger().logError(parameters.getLocalEventId(), getTask(), exception);
                }
                getLogger().error("Unexpected error!", exception);
                result = EasyExtensionTaskResult.ERROR;
            } catch (EasySystemException exception){
                if (!parameters.isStartup()) {
                    getEasyEventLogger().logError(parameters.getLocalEventId(), getTask(), exception);
                }
                throw exception;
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
     * @param parameters the parameters to identify the configuration of action
     * @return if the task can handle the action
     */
    protected abstract boolean canHandle(EasyExtensionActionParameters parameters);

    protected abstract EasyEventTask getTask();

    protected EasyEventLogger getEasyEventLogger() {
        return easyEventLogger;
    }

    public void setEasyEventLogger(EasyEventLogger easyEventLogger) {
        this.easyEventLogger = easyEventLogger;
    }
}

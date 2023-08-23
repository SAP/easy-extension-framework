/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

/**
 * The definition of an easy extension task to perform based on the provided action parameters
 */
public interface EasyExtensionTask {

    /**
     * Perform easy extension task.
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters
     *
     * @return the easy extension task result
     */
    EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionActionParameters parameters);

    /**
     * controls if the task should execute
     *
     * @param parameters the parameters to identify the configuration of action
     * @return if the task can handle the action
     */
    boolean canHandle(EasyExtensionActionParameters parameters);

    EasyEventTask getTask();
}

/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.hook;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

/**
 * The definition of hook to provide the following capabilities:
 * <ul>
 *     <li>execute some operations before executing easy extension tasks</li>
 *     <li>execute some operations after executing easy extension tasks</li>
 * </ul>
 */
public interface EasyExtensionTaskHook {
    /**
     * Executes operations before executing easy extension tasks
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters
     *
     * @return the results of execution
     */
    EasyExtensionTaskResult before(EasyExtension easyExtension, EasyExtensionActionParameters parameters);

    /**
     * Executes operations after executing easy extension tasks
     *
     * @param easyExtension the easy extension
     * @param parameters    the action parameters
     *
     * @return the results of execution
     */
    EasyExtensionTaskResult after(EasyExtension easyExtension, EasyExtensionActionParameters parameters);
}

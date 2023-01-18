/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.hook;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

/**
 * The interface Easy extension init hook.
 */
public interface EasyExtensionTaskHook {
    /**
     * Before.
     *
     * @param easyExtension the easy extension
     * @param parameters    the parameters
     *
     * @return the list
     */
    EasyExtensionTaskResult before(EasyExtension easyExtension, EasyExtensionActionParameters parameters);

    /**
     * After.
     *
     * @param easyExtension the easy extension
     * @param parameters    the parameters
     *
     * @return the list
     */
    EasyExtensionTaskResult after(EasyExtension easyExtension, EasyExtensionActionParameters parameters);
}

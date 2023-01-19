/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

/**
 * The interface Easy extension task.
 */
public interface EasyExtensionTask {

    /**
     * Perform easy extension task result.
     *
     * @param easyExtension the easy extension
     * @param parameters    the parameters
     *
     * @return the easy extension task result
     */
    EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionActionParameters parameters);

}

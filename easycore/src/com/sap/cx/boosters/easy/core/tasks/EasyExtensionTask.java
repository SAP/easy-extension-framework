/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.tasks;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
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
     *
     * @throws EasyCoreException the easy core exception
     */
    EasyExtensionTaskResult perform(EasyExtension easyExtension, EasyExtensionReloadParameters parameters) throws EasyCoreException;

}

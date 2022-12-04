/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;

/**
 * The interface Easy extension init hook.
 */
public interface EasyExtensionTaskHook {
    /**
     * Before init.
     *
     * @param easyExtension the easy extension
     * @param parameters    the parameters
     *
     * @return the list
     */
    EasyExtensionTaskResult beforeInit(EasyExtension easyExtension, EasyExtensionReloadParameters parameters);

    /**
     * After init.
     *
     * @param easyExtension the easy extension
     * @param parameters    the parameters
     *
     * @return the list
     */
    EasyExtensionTaskResult afterInit(EasyExtension easyExtension, EasyExtensionReloadParameters parameters);
}

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.hook;

import com.sap.cx.boosters.easy.core.data.EasyExtension;

/**
 * The interface Easy extension init hook.
 */
public interface EasyExtensionInitHook {
    /**
     * Before init.
     *
     * @param easyExtension the easy extension
     */
    void beforeInit(EasyExtension easyExtension);

    /**
     * After init.
     *
     * @param easyExtension the easy extension
     */
    void afterInit(EasyExtension easyExtension);
}

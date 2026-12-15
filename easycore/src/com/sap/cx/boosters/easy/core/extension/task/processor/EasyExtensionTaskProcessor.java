/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor;

import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;

/**
 * The definition of an easy extension task to perform based on the provided action parameters
 */
public interface EasyExtensionTaskProcessor {

    /**
     * Perform easy extension task.
     *
     * @param task the easy extension task
     */
    void process(EasyExtensionTaskModel task);
}

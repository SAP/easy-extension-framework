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

    /**
     * Called if the installation has failed at this task or at a later one, for the last task first. Takes back what would
     * harm the shop without the rest of the extension. The version that was installed before stays installed.
     *
     * @param task the task that this processor has processed
     */
    default void undo(final EasyExtensionTaskModel task) {
        // Most tasks leave nothing that does harm
    }
}

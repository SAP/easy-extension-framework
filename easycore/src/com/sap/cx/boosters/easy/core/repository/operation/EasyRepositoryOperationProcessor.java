/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;

/**
 * Processes the event for all extensions of a repository.
 */
public interface EasyRepositoryOperationProcessor {

    /**
     * Creates and processes the events of the planned extensions, one after the other. It returns when all nodes are done with all
     * of them. The result is in the logs and in the status of the event.
     *
     * @param localEvent the local event on the master node
     */
    void process(EasyLocalEventModel localEvent);

}

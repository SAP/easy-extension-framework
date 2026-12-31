/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

/**
 * Finds out which extensions of a repository an action processes, in which order, and if the action is possible.
 */
public interface EasyRepositoryOperationPlanner {

    /**
     * Plans an action. This changes nothing.
     *
     * @param repository the repository
     * @param type       one of the types in {@link EasyRepositoryOperations#TYPES}
     * @return the plan
     */
    EasyRepositoryOperationPlan plan(EasyRepositoryModel repository, EasyEventTypeEnum type);

    /**
     * @param repository the repository
     * @throws EasyCoreException if the repository does not allow actions for all its extensions
     */
    void assertAllowed(EasyRepositoryModel repository) throws EasyCoreException;

    /**
     * @param extension the extension
     * @return true if the extension is not installed or has a newer revision
     */
    boolean isInstallationNeeded(EasyExtensionModel extension);

}

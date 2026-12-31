/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import java.util.Set;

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
    default EasyRepositoryOperationPlan plan(final EasyRepositoryModel repository, final EasyEventTypeEnum type) {
        return this.plan(repository, type, Set.of());
    }

    /**
     * Plans an action without some of the extensions. This changes nothing.
     *
     * @param repository         the repository
     * @param type               one of the types in {@link EasyRepositoryOperations#TYPES}
     * @param excludedExtensions the ids of extensions that are left out, only possible for an installation
     * @return the plan. It is a problem if an extension requires one that is left out and not installed
     */
    EasyRepositoryOperationPlan plan(EasyRepositoryModel repository, EasyEventTypeEnum type, Set<String> excludedExtensions);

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

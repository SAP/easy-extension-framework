/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.List;

/**
 * What an action for all extensions of a repository does.
 *
 * @param extensions the extensions, in the order in which they are processed
 * @param problems   the reasons why the action is not possible, empty if it is
 */
public record EasyRepositoryOperationPlan(List<EasyExtensionModel> extensions, List<EasyRepositoryOperationProblem> problems) {

    /**
     * @return the reasons as sentences, empty if the action is possible
     */
    public List<String> messages() {
        return problems.stream().map(EasyRepositoryOperationProblem::message).toList();
    }

}

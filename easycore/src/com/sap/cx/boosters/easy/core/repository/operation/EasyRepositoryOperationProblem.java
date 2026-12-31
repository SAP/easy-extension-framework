/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation;

/**
 * A reason why an action for all extensions of a repository is not possible.
 *
 * @param extensionId the extension that has the problem, or null if it is a problem of the whole action
 * @param message     the reason, a sentence that can be shown to the user
 */
public record EasyRepositoryOperationProblem(String extensionId, String message) {
}

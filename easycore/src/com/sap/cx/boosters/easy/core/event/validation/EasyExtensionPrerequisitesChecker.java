/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.validation;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.List;

/**
 * Finds out what an extension needs and this system does not have. It needs no event, so this is known before an installation is
 * started.
 */
public interface EasyExtensionPrerequisitesChecker {

    /**
     * @param extension the extension to install or to update
     * @return the problems that no other easy extension can solve: the version of the framework, and extensions of SAP Commerce that
     * are not deployed. Each is a sentence for the user
     */
    List<String> findSystemProblems(EasyExtensionModel extension);

    /**
     * @param extension the extension to install or to update
     * @return a sentence for each easy extension that it requires and that is not installed
     */
    List<String> findMissingExtensions(EasyExtensionModel extension);

    /**
     * @param extension the extension to uninstall
     * @return the installed extensions that name it in their requirements, sorted by id
     */
    List<EasyExtensionModel> findDirectDependents(EasyExtensionModel extension);

    /**
     * @param extension the extension to uninstall
     * @return a sentence that names the installed extensions that require it, or nothing
     */
    List<String> findDependentProblems(EasyExtensionModel extension);

}

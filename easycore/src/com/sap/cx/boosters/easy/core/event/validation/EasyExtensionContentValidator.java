/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.validation;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.nio.file.Path;

/**
 * Checks the files of an extension before its installation or its update, on the master node only. Other extensions of the framework can add their own checks
 * to the list <code>easyExtensionContentValidators</code>.
 */
public interface EasyExtensionContentValidator {

    /**
     * Checks the new version of an extension. Nothing of it has been copied or loaded yet.
     *
     * @param extension         the extension to install or to update
     * @param resourceDirectory the directory of its resources in the repository, it does not have to exist
     * @throws jakarta.validation.ValidationException if the extension can't be installed
     */
    void validate(EasyExtensionModel extension, Path resourceDirectory);

}

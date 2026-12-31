/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.validation;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

/**
 * Runs all checks of the files of an extension, see {@link EasyExtensionContentValidator}. It needs no event, so the files can be
 * checked before an installation is started.
 */
public interface EasyExtensionContentChecker {

    /**
     * Checks the version of an extension that is in the repository now. This changes nothing.
     *
     * @param extension the extension to install or to update
     * @throws jakarta.validation.ValidationException if the extension can't be installed
     */
    void check(EasyExtensionModel extension);

}

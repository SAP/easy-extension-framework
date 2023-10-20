/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex;

import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;

import java.io.File;

/**
 * The service for importing the data for easy extensions
 */
public interface EasyImportService {
    /**
     * Imports an impEx script file
     *
     * @param task       the easy extension task
     * @param file       the impex file
     * @param legacyMode if the impex must be imported in the legacy mode
     */
    void importImpexFile(final EasyExtensionTaskModel task, File file, final boolean legacyMode);

    /**
     * Import impEx scripts.
     *
     * @param task           the easy extension task
     * @param impexDirectory the impex directory
     * @param legacyMode     if the impex must be imported in the legacy mode
     */
    void importImpExScripts(final EasyExtensionTaskModel task, File impexDirectory, final boolean legacyMode);

}

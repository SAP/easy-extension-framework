/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import com.sap.cx.boosters.easy.core.data.EasyExtension;

import java.io.File;
import java.io.File;

/**
 * The service for importing the data for easy extensions
 */
public interface EasyImportService {
    /**
     * Imports an impex script file
     *
     * @param easyExtension the easy extension
     * @param file          the impex script file
     * @param legacyMode    if the impex must be imported in the legacy mode
     */
    void importImpexFile(final EasyExtension easyExtension, final File file, final boolean legacyMode);

    /**
     * Import imp ex scripts.
     *
     * @param easyExtension  the easy extension
     * @param impExDirectory the imp ex directory
     * @param legacyMode     the legacy mode
     */
    void importImpExScripts(final EasyExtension easyExtension, final File impExDirectory, final boolean legacyMode);

}

/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.impex;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTask;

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
     * @param eventId       event id
     * @param task          task
     * @param legacyMode    if the impex must be imported in the legacy mode
     */
    void importImpexFile(final EasyExtension easyExtension, final File file, String eventId, EasyEventTask task, final boolean legacyMode);

    /**
     * Import imp ex scripts.
     *
     * @param easyExtension  the easy extension
     * @param impExDirectory the imp ex directory
     * @param eventId        event id
     * @param task           task
     * @param legacyMode     the legacy mode
     */
    void importImpExScripts(final EasyExtension easyExtension, final File impExDirectory, String eventId, EasyEventTask task, final boolean legacyMode);

}

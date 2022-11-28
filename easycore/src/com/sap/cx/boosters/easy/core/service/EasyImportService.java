/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service;

import java.io.File;

/**
 * The service for importing the data for easy extensions
 */
public interface EasyImportService {
    /**
     * Imports an impex script file
     *
     * @param file       the impex script file
     * @param legacyMode if the impex must be imported in the legacy mode
     */
    void importImpexFile(final File file, final boolean legacyMode);

}

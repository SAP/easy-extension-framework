/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.common;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.io.File;
import java.util.Properties;

/**
 * The definition of properties loading behaviour from and file.
 */
public interface FilePropertiesLoader {
    /**
     * Loads properties from a file.
     *
     * @param resource the file resource
     *
     * @return the loaded properties
     *
     * @throws EasyCoreException if an error occurs while loading properties
     */
    Properties loadProperties(final File resource) throws EasyCoreException;
}

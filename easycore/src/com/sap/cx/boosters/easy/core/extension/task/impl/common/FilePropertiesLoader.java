/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.impl.common;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.io.File;
import java.util.Properties;

/**
 * The interface File properties loader.
 */
public interface FilePropertiesLoader {
    /**
     * Load properties properties.
     *
     * @param resource the resource
     *
     * @return the properties
     *
     * @throws EasyCoreException the easy core exception
     */
    Properties loadProperties(final File resource) throws EasyCoreException;
}

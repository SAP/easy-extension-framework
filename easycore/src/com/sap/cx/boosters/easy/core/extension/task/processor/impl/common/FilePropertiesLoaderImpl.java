/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.processor.impl.common;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * The default implementation of {@link FilePropertiesLoader}
 */
public class FilePropertiesLoaderImpl implements FilePropertiesLoader {

    @Override
    public Properties loadProperties(final File resource) {
        try (final var reader = new FileInputStream(resource)) {
            final var props = new Properties();
            props.load(reader);
            return props;
        } catch (final IOException exception) {
            throw new EasyExtensionTaskProcessingException("Can not load properties from " + resource.getAbsolutePath(), exception);
        }
    }
}

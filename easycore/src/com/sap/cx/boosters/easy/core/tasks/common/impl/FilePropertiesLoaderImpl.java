package com.sap.cx.boosters.easy.core.tasks.common.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.tasks.common.FilePropertiesLoader;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class FilePropertiesLoaderImpl implements FilePropertiesLoader {
    /**
     * @param resource
     *
     * @return
     *
     * @throws EasyCoreException
     */
    @Override
    public Properties loadProperties(File resource) throws EasyCoreException {
        try (var reader = new FileInputStream(resource)) {
            final var props = new Properties();
            props.load(reader);
            return props;
        } catch (final IOException e) {
            throw new EasyCoreException("Can not load properties from " + resource.getAbsolutePath(), e);
        }
    }
}

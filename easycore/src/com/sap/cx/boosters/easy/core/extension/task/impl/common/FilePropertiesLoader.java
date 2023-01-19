package com.sap.cx.boosters.easy.core.extension.task.impl.common;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;

import java.io.File;
import java.util.Properties;

public interface FilePropertiesLoader {
    Properties loadProperties(final File resource) throws EasyCoreException;
}

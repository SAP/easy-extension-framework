/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.tasks.impl.install;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.tasks.impl.AbstractEasyExtensionTask;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.util.Config;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Properties;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.EASY_PROPERTIES_FILENAME;

/**
 * The type Easy extension load properties task.
 */
public class EasyExtensionLoadPropertiesTask extends AbstractEasyExtensionTask {
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionLoadPropertiesTask.class);

    @Override
    public EasyExtensionTaskResult performTask(EasyExtension easyExtension, EasyExtensionReloadParameters parameters) throws EasyCoreException {
        if (parameters.isInitPropertiesEnabled()) {
            final var propertiesFile = Paths.get(easyExtension.getPath(), EASY_PROPERTIES_FILENAME);
            if (!Files.exists(propertiesFile)) {
                LOG.debug("'{}' file doesn't exist for easy extension '{}'. Skipping ...", EASY_PROPERTIES_FILENAME, easyExtension.getId());
            } else {
                for (final Map.Entry<Object, Object> envProp : loadProperties(propertiesFile.toFile()).entrySet()) {
                    setProperty(envProp.getKey().toString(), envProp.getValue());
                }
            }
        } else {
            LOG.debug("Reload parameters disabled properties loading for easy extension : {}", easyExtension.getId());
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    private void setProperty(String key, Object valueObject) {
        String value = valueObject == null ? StringUtils.EMPTY : valueObject.toString();
        Config.setParameter(key, value);
    }

    private Properties loadProperties(final File resource) throws EasyCoreException {
        try (var reader = new FileInputStream(resource)) {
            final var props = new Properties();
            props.load(reader);
            return props;
        } catch (final IOException e) {
            throw new EasyCoreException("Can not load properties from " + resource.getAbsolutePath(), e);
        }
    }
}

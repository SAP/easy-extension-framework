/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.extension.task.history.impl;

import com.sap.cx.boosters.easy.core.extension.task.history.PropertiesHistoryManager;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The default implementation of {@link PropertiesHistoryManager}.
 */
public class DefaultPropertiesHistoryManager implements PropertiesHistoryManager {

    /**
     * The logger constant {@link DefaultPropertiesHistoryManager}
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultPropertiesHistoryManager.class);

    /**
     * The map instance to maintain the extension's properties modification history
     */
    private static final Map<String, Map<String, Pair<Object, Object>>> EXTENSIONS_PROPERTIES_HISTORY =
            new ConcurrentHashMap<>();

    /**
     * The instance of {@link ConfigurationService}
     */
    private ConfigurationService configurationService;

    @Override
    public void logToHistory(final EasyExtensionModel easyExtension, final String key, final Object value) {

        LOGGER.debug("Logging property value history for easy extension '{}'", easyExtension.getId());

        if (!EXTENSIONS_PROPERTIES_HISTORY.containsKey(easyExtension.getId())) {
            EXTENSIONS_PROPERTIES_HISTORY.put(easyExtension.getId(), new ConcurrentHashMap<>());
        }

        final Map<String, Pair<Object, Object>> extensionPropertiesHistory = EXTENSIONS_PROPERTIES_HISTORY.get(easyExtension.getId());

        final Object existingValue = configurationService.getConfiguration().getProperty(key);

        if (existingValue != value) {
            extensionPropertiesHistory.put(key, Pair.of(value,
                    configurationService.getConfiguration().getProperty(key)));
        }

        LOGGER.debug("Logged property value history for easy extension '{}'", easyExtension.getId());

    }

    @Override
    public void restoreFromHistory(final EasyExtensionModel easyExtension, final String key) {
        LOGGER.debug("Restoring property value history for easy extension '{}'", easyExtension.getId());
        if (EXTENSIONS_PROPERTIES_HISTORY.containsKey(easyExtension.getId())) {
            final Map<String, Pair<Object, Object>> extensionPropertiesHistory = EXTENSIONS_PROPERTIES_HISTORY.get(easyExtension.getId());

            if (extensionPropertiesHistory.containsKey(key)) {
                final Pair<Object, Object> historyPair = extensionPropertiesHistory.get(key);
                final Object oldValue = historyPair.getRight();
                final Object modifiedValue = historyPair.getLeft();
                final Object currentValue = configurationService.getConfiguration().getProperty(key);
                if (Objects.equals(currentValue, modifiedValue)) {
                    configurationService.getConfiguration().setProperty(key, oldValue);
                } else {
                    LOGGER.debug("Ignore restore as the property value is already modified further.");
                }
                extensionPropertiesHistory.remove(key);
            }
        }

        LOGGER.debug("Restoring property value history for easy extension '{}'", easyExtension.getId());
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}

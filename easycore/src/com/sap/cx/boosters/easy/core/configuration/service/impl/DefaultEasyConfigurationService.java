/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class DefaultEasyConfigurationService implements EasyConfigurationService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyConfigurationService.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private EasyExtensionService easyExtensionService;

    /**
     * Gets all configuration configured for all Easy Extensions.
     *
     * @return Map that is a merge of all JSON configuration parameters
     */
    public Map<String, Object> getConfiguration() {
        Map<String, Object> configuration = new HashMap<>();
        List<EasyExtensionModel> extensions = easyExtensionService.getInstalledExtensions();
        extensions.forEach(easyExtension -> mergeConfiguration(configuration, easyExtension));
        return configuration;
    }

    /**
     * Gets the configurations for an easy extension
     *
     * @param extension the easy extension
     * @return Map that contains easy extension's JSON configuration parameters
     */
    @Override
    public Map<String, Object> getConfigurationForExtension(EasyExtensionModel extension) {
        Map<String, Object> configurations;
        try {
            String extensionConfig = extension.getConfiguration();
            if (null == extensionConfig) {
                configurations = Collections.emptyMap();
            } else {
                configurations = OBJECT_MAPPER.readValue(extensionConfig, OBJECT_MAPPER.getTypeFactory().constructParametricType(LinkedHashMap.class, String.class, Object.class));
            }
        } catch (JsonProcessingException exception) {
            LOG.debug("Failed to read configurations.");
            configurations = Collections.emptyMap();
        }
        return configurations;
    }

    private void mergeConfiguration(Map<String, Object> configuration, EasyExtensionModel easyExtension) {
        String sConfiguration = easyExtension.getConfiguration();
        if (sConfiguration != null && !sConfiguration.isEmpty()) {
            configuration.putAll(this.getConfigurationForExtension(easyExtension));
        }
    }

    public EasyExtensionService getEasyExtensionService() {
        return easyExtensionService;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

}

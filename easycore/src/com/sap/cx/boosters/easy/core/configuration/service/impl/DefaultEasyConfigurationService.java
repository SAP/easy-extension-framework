/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service.impl;

import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationService;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import groovy.json.JsonSlurper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DefaultEasyConfigurationService implements EasyConfigurationService {

    private EasyExtensionService easyExtensionService;

    /**
     * Gets all configuration configured for all Easy Extensions.
     *
     * @return Map that is a merge of all JSON configuration parameters
     */
    public Map<String, Object> getConfiguration() {
        Map<String, Object> configuration = new HashMap<>();
        List<EasyExtensionModel> extensions = easyExtensionService.getInstalledExtensions();
        extensions.forEach(extension -> configuration.putAll(getConfigurationForExtension(extension)));
        return configuration;
    }

    @Override
    public Map<String, Object> getConfigurationForExtension(EasyExtensionModel extension) {
        Map<String, Object> configuration = new HashMap<>();

        String sConfiguration = extension.getConfiguration();
        if (sConfiguration != null && !sConfiguration.isEmpty()) {
            JsonSlurper jsonSlurper = new JsonSlurper();
            configuration = (Map) jsonSlurper.parseText(sConfiguration);
        }

        return configuration;
    }

    public EasyExtensionService getEasyExtensionService() {
        return easyExtensionService;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

}
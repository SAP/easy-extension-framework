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

    Map<String, Object> configuration = new HashMap<>();

    /**
     * Gets all configuration configured for all Easy Extensions.
     *
     * @return Map that is a merge of all JSON configuration parameters
     */
    public Map<String, Object> getConfiguration() {
        List<EasyExtensionModel> extensions = easyExtensionService.getInstalledExtensions();
        extensions.forEach(easyExtension -> mergeConfiguration(easyExtension));
        return configuration;
    }

    private void mergeConfiguration(EasyExtensionModel easyExtension) {
        String sConfiguration = easyExtension.getConfiguration();
        if (sConfiguration != null && !sConfiguration.isEmpty()) {
            JsonSlurper jsonSlurper = new JsonSlurper();
            Map<String, Object> extensionConfiguration = (Map) jsonSlurper.parseText(sConfiguration);
            configuration.putAll(extensionConfiguration);
        }
    }

    public EasyExtensionService getEasyExtensionService() {
        return easyExtensionService;
    }

    public void setEasyExtensionService(EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

}
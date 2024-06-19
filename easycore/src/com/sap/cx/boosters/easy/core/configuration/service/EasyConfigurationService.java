/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.Map;

public interface EasyConfigurationService {

    /**
     * Gets all configuration configured by all Easy Extensions.
     *
     * @return Map that is a merge of all JSON configuration parameters
     */
    Map<String, Object> getConfiguration();

    Map<String, Object> getConfigurationForExtension(EasyExtensionModel extension);

}
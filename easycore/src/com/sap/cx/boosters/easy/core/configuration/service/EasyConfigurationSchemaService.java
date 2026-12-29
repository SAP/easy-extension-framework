/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;

import java.util.Map;

public interface EasyConfigurationSchemaService {

    /**
     * Gets the values for the placeholders that an installation wizard can use, for example <code>${websiteUids}</code>.
     *
     * @return the name of each placeholder, and its values as JSON strings separated by commas
     */
    Map<String, Object> getVariables();

    /**
     * Gets the configuration schema of an extension with the known placeholders replaced by their values.
     * Everything else stays as it is, because the schema is data and must never be evaluated.
     *
     * @param extension the easy extension
     * @return the schema, or null if the extension has none
     * @throws JsonProcessingException if the schema is not valid JSON
     */
    Map<String, Object> getResolvedSchema(EasyExtensionModel extension) throws JsonProcessingException;

}
/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types;

import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;

import java.io.IOException;
import java.nio.file.Path;

/**
 * The interface Easy type service.
 */
public interface EasyTypeSystemService {

    /**
     * Create or update easy types.
     *
     * @param location the location
     */
    void createOrUpdateEasyTypes(Path location);

    /**
     * Deserializes the <code>easytypes.json</code> configuration into {@link EasyTypeDefinition}
     *
     * @param pathToEasyTypesConfig the path to the <code>easytypes.json</code> configuration
     * @return the deserialized easy types definitions into {@link EasyTypeDefinition}
     * @throws IOException when failed to read the <code>easytypes.json</code> configurations
     */
    EasyTypeDefinition getDefinition(Path pathToEasyTypesConfig) throws IOException;
}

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
    void createOrUpdateEasyTypes(String location);

    EasyTypeDefinition getDefinition(Path pathToEasyTypesConfig) throws IOException;
}

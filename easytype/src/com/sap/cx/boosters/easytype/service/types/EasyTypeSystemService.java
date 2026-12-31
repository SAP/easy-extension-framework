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
     * Removes the dynamic attributes of the installed version of an extension that are not used any more, because their
     * handlers are beans of this version.
     *
     * @param installed the <code>easytypes.json</code> of the installed version, it does not need to exist
     * @param next      the <code>easytypes.json</code> of the version that replaces it, it does not need to exist. Null if
     *                  the extension is uninstalled
     */
    void removeUnusedDynamicAttributes(Path installed, Path next);

    /**
     * Removes the one-to-many relations of the installed version of an extension that are not used any more. The columns with
     * the links stay in the database.
     *
     * @param installed the <code>easytypes.json</code> of the installed version, it does not need to exist
     * @param next      the <code>easytypes.json</code> of the version that replaces it, it does not need to exist. Null if
     *                  the extension is uninstalled
     */
    void removeUnusedRelations(Path installed, Path next);

    /**
     * Lets the models on this node read the attributes of these types again. Call it on each node, after its caches are
     * cleared.
     *
     * @param easyTypesJSONPath an <code>easytypes.json</code>, it does not need to exist
     */
    void refreshAttributes(Path easyTypesJSONPath);

    /**
     * Deserializes the <code>easytypes.json</code> configuration into {@link EasyTypeDefinition}
     *
     * @param pathToEasyTypesConfig the path to the <code>easytypes.json</code> configuration
     * @return the deserialized easy types definitions into {@link EasyTypeDefinition}
     * @throws IOException when failed to read the <code>easytypes.json</code> configurations
     */
    EasyTypeDefinition getDefinition(Path pathToEasyTypesConfig) throws IOException;
}

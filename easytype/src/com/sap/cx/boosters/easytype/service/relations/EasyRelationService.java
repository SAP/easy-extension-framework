/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations;

import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;

/**
 * Creates, updates and removes the relations of easy extensions.
 */
public interface EasyRelationService extends EasyTypeService<Relation, RelationMetaTypeModel> {

    /**
     * Removes the one-to-many relations that an extension does not have any more. The columns and their values stay, so the
     * items are linked again when the relation comes back.
     *
     * @param installed the types of the installed version, null if there are none
     * @param next      the types of the version that replaces it, null if the extension is uninstalled
     */
    void removeUnused(EasyTypeDefinition installed, EasyTypeDefinition next);
}

/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types;

import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;

/**
 * Checks the type codes of easy types before the types are created.
 */
public interface EasyTypeCodeValidator {

    /**
     * Checks the type codes of all item types and relations that do not exist yet.
     *
     * @param definition the content of an easytypes.json file
     * @throws com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException if a code can't be used,
     *                                                                                                     the message names all of them
     */
    void validate(EasyTypeDefinition definition);

}

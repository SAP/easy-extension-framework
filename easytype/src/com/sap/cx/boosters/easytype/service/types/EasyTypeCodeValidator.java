/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types;

import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;

/**
 * Checks the type codes of easy types before an extension is installed or updated.
 */
public interface EasyTypeCodeValidator {

    /**
     * Checks the type codes of all item types and relations. New types need a free one, and an existing easy type must keep its own.
     *
     * @param definition the content of an easytypes.json file
     * @throws jakarta.validation.ValidationException if a code can't be used, the message names all of them
     */
    void validate(EasyTypeDefinition definition);

}

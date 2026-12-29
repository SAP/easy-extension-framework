/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.event.validation;

import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentValidator;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easytype.service.types.EasyTypeCodeValidator;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import jakarta.validation.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.EASY_TYPE_JSON_FILENAME;

/**
 * Checks the easy types of an extension before its installation starts.
 */
public class EasyTypesContentValidator implements EasyExtensionContentValidator {

    private EasyTypeSystemService easyTypeSystemService;

    private EasyTypeCodeValidator easyTypeCodeValidator;

    @Override
    public void validate(final EasyExtensionModel extension, final Path resourceDirectory) {
        final Path easyTypes = resourceDirectory.resolve(EASY_TYPE_JSON_FILENAME);
        if (!Files.exists(easyTypes)) {
            return;
        }
        try {
            easyTypeCodeValidator.validate(easyTypeSystemService.getDefinition(easyTypes));
        } catch (final IOException exception) {
            throw new ValidationException(String.format("The file '%s' of easy extension '%s' can't be read: %s", EASY_TYPE_JSON_FILENAME, extension.getId(), exception.getMessage()), exception);
        }
    }

    public void setEasyTypeSystemService(final EasyTypeSystemService easyTypeSystemService) {
        this.easyTypeSystemService = easyTypeSystemService;
    }

    public void setEasyTypeCodeValidator(final EasyTypeCodeValidator easyTypeCodeValidator) {
        this.easyTypeCodeValidator = easyTypeCodeValidator;
    }

}

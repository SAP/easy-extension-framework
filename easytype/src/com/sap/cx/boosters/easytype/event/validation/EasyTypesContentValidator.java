/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.event.validation;

import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentValidator;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.relations.OneToManyRelation;
import com.sap.cx.boosters.easytype.service.types.EasyTypeCodeValidator;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import jakarta.validation.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
            final EasyTypeDefinition definition = easyTypeSystemService.getDefinition(easyTypes);
            easyTypeCodeValidator.validate(definition);
            validateRelations(definition);
        } catch (final IOException exception) {
            throw new ValidationException(String.format("The file '%s' of easy extension '%s' can't be read: %s", EASY_TYPE_JSON_FILENAME, extension.getId(), exception.getMessage()), exception);
        }
    }

    private static void validateRelations(final EasyTypeDefinition definition) {
        final List<String> problems = Objects.requireNonNullElse(definition.getRelations(), Set.<Relation>of()).stream().filter(OneToManyRelation::isOneToMany)
                .flatMap(relation -> OneToManyRelation.findProblems(relation).stream().map(problem -> String.format("'%s': %s", relation.getCode(), problem))).toList();
        if (!problems.isEmpty()) {
            throw new ValidationException(String.format("The extension can't be installed, because these relations can't be created: %s.", String.join("; ", problems)));
        }
    }

    public void setEasyTypeSystemService(final EasyTypeSystemService easyTypeSystemService) {
        this.easyTypeSystemService = easyTypeSystemService;
    }

    public void setEasyTypeCodeValidator(final EasyTypeCodeValidator easyTypeCodeValidator) {
        this.easyTypeCodeValidator = easyTypeCodeValidator;
    }

}

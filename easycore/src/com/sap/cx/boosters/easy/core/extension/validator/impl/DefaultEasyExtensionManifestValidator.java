package com.sap.cx.boosters.easy.core.extension.validator.impl;

import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.extension.validator.EasyExtensionManifestValidator;
import org.apache.commons.collections4.CollectionUtils;

import jakarta.validation.ValidationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNullStandardMessage;

public class DefaultEasyExtensionManifestValidator implements EasyExtensionManifestValidator {
    @Override
    public void validate(Path path) throws ValidationException {
        validateParameterNotNullStandardMessage("path", path);
        Path easyJSONFilePath = Path.of(path.toString(), EasyCoreConstants.EASY_JSON_FILENAME);
        if (!easyJSONFilePath.toFile().exists()) {
            throw new ValidationException("Extension manifest 'easy.json' not found at path specified.");
        }
        SchemaRegistry registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
        Schema jsonSchema = registry.getSchema(getClass().getResourceAsStream("/schema/easy-extension-schema.json"), InputFormat.JSON);

        try {
            String content = Files.readString(easyJSONFilePath);
            List<Error> errors = jsonSchema.validate(content, InputFormat.JSON);
            if (CollectionUtils.isNotEmpty(errors)) {
                StringBuilder errorMessageBuilder = new StringBuilder("The extension manifest 'easy.json' is not valid. Errors are: ");
                errors.forEach(errorMessageBuilder::append);
                throw new ValidationException(errorMessageBuilder.toString());
            }
        } catch (IOException exception) {
            throw new ValidationException("Failed to read the manifest 'easy.json'", exception);
        }

    }
}

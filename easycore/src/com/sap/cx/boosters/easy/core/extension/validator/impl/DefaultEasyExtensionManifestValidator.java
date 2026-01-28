package com.sap.cx.boosters.easy.core.extension.validator.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.extension.validator.EasyExtensionManifestValidator;
import org.apache.commons.collections4.CollectionUtils;

import jakarta.validation.ValidationException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNullStandardMessage;

public class DefaultEasyExtensionManifestValidator implements EasyExtensionManifestValidator {
    @Override
    public void validate(Path path) throws ValidationException {
        validateParameterNotNullStandardMessage("path", path);
        Path easyJSONFilePath = Path.of(path.toString(), EasyCoreConstants.EASY_JSON_FILENAME);
        if (!easyJSONFilePath.toFile().exists()) {
            throw new ValidationException("Extension manifest 'easy.json' not found at path specified.");
        }

        JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V4);
        JsonSchema jsonSchema = factory.getSchema(getClass().getResourceAsStream("/schema/easy-extension-schema.json"));
        ObjectMapper mapper = new ObjectMapper();
        try {
            JsonNode jsonNode = mapper.readTree(easyJSONFilePath.toFile());
            Set<ValidationMessage> errors = jsonSchema.validate(jsonNode);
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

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
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateParameterNotNullStandardMessage;

public class DefaultEasyExtensionManifestValidator implements EasyExtensionManifestValidator {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public void validate(final Path path) throws ValidationException {
        validateParameterNotNullStandardMessage("path", path);
        final Path easyJSONFilePath = Path.of(path.toString(), EasyCoreConstants.EASY_JSON_FILENAME);
        if (!easyJSONFilePath.toFile().exists()) {
            throw new ValidationException("Extension manifest 'easy.json' not found at path specified.");
        }

        final JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);

        try (InputStream schemaStream = getClass().getResourceAsStream("/schema/easy-extension-schema.json")) {
            if (schemaStream == null) {
                throw new ValidationException("Schema 'easy-extension-schema.json' not found on classpath.");
            }
            final JsonSchema jsonSchema = factory.getSchema(schemaStream);
            final JsonNode manifestNode = OBJECT_MAPPER.readTree(Files.readString(easyJSONFilePath));
            final Set<ValidationMessage> errors = jsonSchema.validate(manifestNode);
            if (CollectionUtils.isNotEmpty(errors)) {
                final StringBuilder errorMessageBuilder = new StringBuilder(String.format("The extension manifest 'easy.json' of '%s' is not valid. Errors are: ", path.getFileName()));
                errors.forEach(errorMessageBuilder::append);
                throw new ValidationException(errorMessageBuilder.toString());
            }
        } catch (IOException exception) {
            throw new ValidationException(String.format("Failed to read the manifest 'easy.json' of '%s'.", path.getFileName()), exception);
        }
    }
}

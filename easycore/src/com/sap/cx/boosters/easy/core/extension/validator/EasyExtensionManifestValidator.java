package com.sap.cx.boosters.easy.core.extension.validator;

import jakarta.validation.ValidationException;
import java.nio.file.Path;

public interface EasyExtensionManifestValidator {
    void validate(Path path) throws ValidationException;

}

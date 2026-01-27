package com.sap.cx.boosters.easy.core.extension.validator;

import com.sap.cx.boosters.easy.core.extension.validator.impl.DefaultEasyExtensionManifestValidator;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;

import jakarta.validation.ValidationException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Objects;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

@UnitTest
public class EasyExtensionManifestValidatorTest {

    private EasyExtensionManifestValidator validator;

    @Before
    public void setUp() throws Exception {
        validator = new DefaultEasyExtensionManifestValidator();
    }

    @Test
    public void validate() {
        URL filePath = Objects.requireNonNull(getClass().getResource("/easycore/test/extension/validator/valid"));
        assertNotNull(filePath);
        validator.validate(Path.of(filePath.getFile()));
    }

    @Test
    public void validateMissingId() {
        URL filePath = Objects.requireNonNull(getClass().getResource("/easycore/test/extension/validator/invalid-id"));
        assertNotNull(filePath);
        var path = Path.of(filePath.getFile());
        assertThrows(ValidationException.class, () -> validator.validate(path));
    }

    @Test
    public void validateMissingGroupId() {
        URL filePath = Objects.requireNonNull(getClass().getResource("/easycore/test/extension/validator/invalid-groupid"));
        assertNotNull(filePath);
        var path = Path.of(filePath.getFile());
        assertThrows(ValidationException.class, () -> validator.validate(path));
    }
}

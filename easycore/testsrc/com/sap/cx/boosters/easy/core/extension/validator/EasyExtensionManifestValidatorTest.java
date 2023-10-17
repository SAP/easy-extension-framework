package com.sap.cx.boosters.easy.core.extension.validator;

import com.sap.cx.boosters.easy.core.extension.validator.impl.DefaultEasyExtensionManifestValidator;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;

import javax.validation.ValidationException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Objects;

import static org.junit.Assert.assertNotNull;

@UnitTest
public class EasyExtensionManifestValidatorTest {

    private EasyExtensionManifestValidator validator;

    @Before
    public void setUp() throws Exception {
        validator = new DefaultEasyExtensionManifestValidator();
    }

    @Test
    public void validate() {
        URL filePath = Objects.requireNonNull(getClass().getResource("/easycore/test/extension/validator/valid/easy.json"));
        assertNotNull(filePath);
        validator.validate(Path.of(filePath.getFile()));
    }

    @Test(expected = ValidationException.class)
    public void validateMissingId() {
        URL filePath = Objects.requireNonNull(getClass().getResource("/easycore/test/extension/validator/invalid/easy-missing-id.json"));
        assertNotNull(filePath);
        validator.validate(Path.of(filePath.getFile()));
    }

    @Test(expected = ValidationException.class)
    public void validateMissingGroupId() {
        URL filePath = Objects.requireNonNull(getClass().getResource("/easycore/test/extension/validator/invalid/easy-missing-id.json"));
        assertNotNull(filePath);
        validator.validate(Path.of(filePath.getFile()));
    }
}
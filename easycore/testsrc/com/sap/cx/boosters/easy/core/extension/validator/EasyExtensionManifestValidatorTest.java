package com.sap.cx.boosters.easy.core.extension.validator;

import com.sap.cx.boosters.easy.core.extension.validator.impl.DefaultEasyExtensionManifestValidator;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.validation.ValidationException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@UnitTest
class EasyExtensionManifestValidatorTest {

    private EasyExtensionManifestValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DefaultEasyExtensionManifestValidator();
    }

    static Stream<Arguments> validManifestPaths() {
        return Stream.of(
                Arguments.of("/easycore/test/extension/validator/valid")
        );
    }

    static Stream<Arguments> invalidManifestPaths() {
        return Stream.of(
                Arguments.of("/easycore/test/extension/validator/invalid-id",      "missing id"),
                Arguments.of("/easycore/test/extension/validator/invalid-groupid", "missing groupId")
        );
    }

    @ParameterizedTest(name = "validate passes for [{index}] path={0}")
    @MethodSource("validManifestPaths")
    void validateValid(final String resourcePath) {
        final URL url = Objects.requireNonNull(getClass().getResource(resourcePath),
                "Test resource not found: " + resourcePath);
        final Path path = Path.of(url.getFile());
        assertDoesNotThrow(() -> validator.validate(path),
                "Validation must not throw for a valid manifest at: " + resourcePath);
    }

    @ParameterizedTest(name = "validate throws ValidationException [{index}] path={0} ({1})")
    @MethodSource("invalidManifestPaths")
    void validateInvalid(final String resourcePath, final String description) {
        final URL url = Objects.requireNonNull(getClass().getResource(resourcePath),
                "Test resource not found: " + resourcePath);
        final Path path = Path.of(url.getFile());
        assertThrows(ValidationException.class, () -> validator.validate(path),
                "Validation must throw ValidationException for invalid manifest (" + description + ") at: " + resourcePath);
    }
}

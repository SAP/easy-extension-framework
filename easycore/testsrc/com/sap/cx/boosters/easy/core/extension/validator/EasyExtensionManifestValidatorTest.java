package com.sap.cx.boosters.easy.core.extension.validator;

import com.sap.cx.boosters.easy.core.extension.validator.impl.DefaultEasyExtensionManifestValidator;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import jakarta.validation.ValidationException;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        final ValidationException exception = assertThrows(ValidationException.class, () -> validator.validate(path),
                "Validation must throw ValidationException for invalid manifest (" + description + ") at: " + resourcePath);
        assertTrue(exception.getMessage().contains("'" + path.getFileName() + "'"), exception.getMessage());
    }

    /** A repository has many extensions, so the error must name the one to correct. */
    @Test
    void validateBrokenJson(@TempDir final Path repository) throws IOException {
        final Path extension = Files.createDirectory(repository.resolve("brokenextension"));
        Files.writeString(extension.resolve("easy.json"), "{ \"id\": ");

        final ValidationException exception = assertThrows(ValidationException.class, () -> validator.validate(extension));

        assertEquals("Failed to read the manifest 'easy.json' of 'brokenextension'.", exception.getMessage());
    }
}

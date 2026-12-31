/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.event.validation;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easytype.service.types.EasyTypeCodeValidator;
import com.sap.cx.boosters.easytype.service.types.impl.EasyTypeSystemServiceImpl;
import de.hybris.bootstrap.annotations.UnitTest;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@UnitTest
class EasyTypesContentValidatorTest {

    @TempDir
    private Path directory;

    private final EasyTypeCodeValidator codeValidator = mock(EasyTypeCodeValidator.class);

    private final EasyExtensionModel extension = mock(EasyExtensionModel.class);

    private final EasyTypesContentValidator validator = new EasyTypesContentValidator();

    @BeforeEach
    void setUp() {
        when(extension.getId()).thenReturn("helloworld");
        validator.setEasyTypeSystemService(new EasyTypeSystemServiceImpl());
        validator.setEasyTypeCodeValidator(codeValidator);
    }

    @Test
    void typesOfTheFileAreChecked() throws IOException {
        this.write("{\"itemtypes\": [{\"code\": \"One\", \"deployment\": {\"table\": \"ones\", \"typecode\": \"25000\"}}]}");

        validator.validate(extension, directory);

        verify(codeValidator).validate(argThat(definition -> definition.getItemtypes().iterator().next().getDeployment().getTypecode() == 25000));
    }

    @Test
    void wrongTypeCodeStopsTheInstallation() throws IOException {
        this.write("{}");
        final ValidationException wrongCode = new ValidationException("wrong code");
        doThrow(wrongCode).when(codeValidator).validate(any());

        assertSame(wrongCode, assertThrows(ValidationException.class, () -> validator.validate(extension, directory)));
    }

    @Test
    void unreadableFileStopsTheInstallation() throws IOException {
        this.write("{\"itemtypes\": [");

        final String message = assertThrows(ValidationException.class, () -> validator.validate(extension, directory)).getMessage();

        assertTrue(message.startsWith("The file 'easytypes.json' of easy extension 'helloworld' can't be read"), message);
    }

    @Test
    void wrongRelationStopsTheInstallation() throws IOException {
        this.write("""
                {"relations": [
                  {"code": "Good", "sourceElement": {"qualifier": "a", "type": "A", "cardinality": "one"}, "targetElement": {"qualifier": "b", "type": "B", "cardinality": "many"}},
                  {"code": "Wrong", "sourceElement": {"qualifier": "a", "type": "A", "cardinality": "one"}, "targetElement": {"qualifier": "b", "type": "B", "cardinality": "one"}}
                ]}""");

        final String message = assertThrows(ValidationException.class, () -> validator.validate(extension, directory)).getMessage();

        assertTrue(message.contains("'Wrong': one-to-one is not possible"), message);
        assertFalse(message.contains("'Good'"), message);
    }

    /** They are not checked before the installation, so that an extension that works today is still accepted. */
    @Test
    void manyToManyRelationIsAccepted() throws IOException {
        this.write("{\"relations\": [{\"code\": \"Old\", \"sourceElement\": {\"cardinality\": \"many\"}, \"targetElement\": {\"cardinality\": \"many\"}}]}");

        assertDoesNotThrow(() -> validator.validate(extension, directory));
    }

    @Test
    void extensionWithoutTypesIsAccepted() {
        assertDoesNotThrow(() -> validator.validate(extension, directory));
        assertDoesNotThrow(() -> validator.validate(extension, directory.resolve("missing")));

        verifyNoInteractions(codeValidator);
    }

    private void write(final String content) throws IOException {
        Files.writeString(directory.resolve("easytypes.json"), content);
    }

}

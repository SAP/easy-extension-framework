/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentValidator;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@UnitTest
class EasyExtensionContentEventValidatorTest {

    private final EasyExtensionContentValidator contentValidator = mock(EasyExtensionContentValidator.class);

    private final EasyExtensionModel extension = mock(EasyExtensionModel.class);

    private final EasyEventModel event = mock(EasyEventModel.class);

    private final EasyExtensionContentEventValidator validator = new EasyExtensionContentEventValidator();

    @BeforeEach
    void setUp() {
        final EasyCoreHelper helper = mock(EasyCoreHelper.class);
        when(helper.easyEnabled()).thenReturn(true);
        when(helper.getRepositoryDirectory(extension)).thenReturn("/repository/helloworld");
        when(event.getExtension()).thenReturn(extension);
        when(extension.getGroovyMainPath()).thenReturn("src/main/groovy");
        validator.setEasyCoreHelper(helper);
        validator.setEasyExtensionContentValidators(List.of(contentValidator));
    }

    @Test
    void newFilesInTheRepositoryAreCheckedBeforeAnInstallation() {
        when(event.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);

        validator.validate(event);

        verify(contentValidator).validate(extension, Path.of("/repository/helloworld/src/main/resources"));
    }

    @ParameterizedTest
    @EnumSource(names = {"REINSTALL_EXTENSION", "UNINSTALL_EXTENSION"})
    void installedFilesAreNotCheckedAgain(final EasyEventTypeEnum type) {
        when(event.getType()).thenReturn(type);

        validator.validate(event);

        verifyNoInteractions(contentValidator);
    }

    @Test
    void extensionWithoutGroovySourcePathIsAccepted() {
        when(event.getType()).thenReturn(EasyEventTypeEnum.INSTALL_EXTENSION);
        when(extension.getGroovyMainPath()).thenReturn(null);

        assertDoesNotThrow(() -> validator.validate(event));

        verifyNoInteractions(contentValidator);
    }

}

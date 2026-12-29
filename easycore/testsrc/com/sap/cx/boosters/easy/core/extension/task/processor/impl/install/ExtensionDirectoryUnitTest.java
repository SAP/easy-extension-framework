/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests from which of the two directories of an extension the tasks read.
 */
@UnitTest
class ExtensionDirectoryUnitTest {

    @ParameterizedTest(name = "{0}, startup {1}: directory {2}")
    @CsvSource({
            "INSTALL_EXTENSION, false, /available",
            "REINSTALL_EXTENSION, false, /installed",
            "REINSTALL_EXTENSION, true, /installed"
    })
    void onlyAnInstallationReadsTheAvailableDirectory(final EasyEventTypeEnum type, final boolean startup, final String expected) {
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getGroovyMainPath()).thenReturn("src/main/groovy");
        final EasyEventModel event = mock(EasyEventModel.class);
        when(event.getType()).thenReturn(type);
        when(event.getStartup()).thenReturn(startup);
        when(event.getExtension()).thenReturn(extension);
        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        when(localEvent.getGlobalEvent()).thenReturn(event);
        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        when(task.getLocalEvent()).thenReturn(localEvent);
        final EasyHelper easyHelper = mock(EasyHelper.class);
        when(easyHelper.getAvailableVersionDirectory(event)).thenReturn("/available");
        when(easyHelper.getInstallationDirectory(extension)).thenReturn("/installed");
        when(easyHelper.getInstallationDirectory(event)).thenReturn("/installed");

        final TestProcessor processor = new TestProcessor();
        processor.setEasyHelper(easyHelper);
        processor.setEasyLogger(mock(com.sap.cx.boosters.easy.core.event.logger.EasyLogger.class));

        assertEquals(expected, processor.getExtensionDirectory(task));
        assertEquals(Path.of(expected, "src/main/groovy").toString(), processor.getGroovySrcExtensionPath(task));
    }

    private static class TestProcessor extends AbstractEasyExtensionGroovyTaskProcessor {
        @Override
        protected void processTask(final EasyExtensionTaskModel task) {
            // Only the directories are tested
        }

        @Override
        protected String getExtensionDirectory(final EasyExtensionTaskModel task) {
            return super.getExtensionDirectory(task);
        }
    }
}

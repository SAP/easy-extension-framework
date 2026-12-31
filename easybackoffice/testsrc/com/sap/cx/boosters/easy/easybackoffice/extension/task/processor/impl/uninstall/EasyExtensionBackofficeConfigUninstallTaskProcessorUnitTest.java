/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.uninstall;

import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeConfigurationFiles;
import java.util.Set;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsRegistry;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.BackofficeEasyExtensionTaskUtil;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.event.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

/**
 * Unit tests for {@link EasyExtensionBackofficeConfigUninstallTaskProcessor}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyExtensionBackofficeConfigUninstallTaskProcessor Unit Tests")
class EasyExtensionBackofficeConfigUninstallTaskProcessorUnitTest {

    private EasyExtensionBackofficeConfigUninstallTaskProcessor processor;

    @Mock
    private BackofficeEasyExtensionTaskUtil backofficeEasyExtensionTaskUtil;

    @Mock
    private EventService eventService;

    @Mock
    private EasyLogger easyLogger;

    @Mock
    private EasyExtensionService easyExtensionService;

    @Mock
    private BackofficeComponentsRegistry backofficeComponentsRegistry;

    private final BackofficeConfigurationFiles files = new BackofficeConfigurationFiles();

    @BeforeEach
    void setUp() {
        processor = new EasyExtensionBackofficeConfigUninstallTaskProcessor();
        processor.setBackofficeEasyExtensionTaskUtil(backofficeEasyExtensionTaskUtil);
        processor.setEventService(eventService);
        processor.setEasyLogger(easyLogger);
        processor.setEasyExtensionService(easyExtensionService);
        processor.setBackofficeComponentsRegistry(backofficeComponentsRegistry);
        processor.setBackofficeConfigurationFiles(files);
        files.put("myExt", List.of(Path.of("myExt-backoffice-config.xml")));
        files.put("other", List.of());
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private EasyExtensionTaskModel buildTask() {
        final EasyRepositoryModel repo = mock(EasyRepositoryModel.class);
        when(repo.getCode()).thenReturn("myRepo");

        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getId()).thenReturn("myExt");

        final EasyEventModel globalEvent = mock(EasyEventModel.class);
        when(globalEvent.getExtension()).thenReturn(extension);
        when(globalEvent.getRepository()).thenReturn(repo);

        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        when(localEvent.getCode()).thenReturn("EVT-001");
        when(localEvent.getGlobalEvent()).thenReturn(globalEvent);

        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        when(task.getLocalEvent()).thenReturn(localEvent);
        when(task.getType()).thenReturn(EasyExtensionTaskType.BACKOFFICECONFIGUNINSTALL);

        return task;
    }

    // -----------------------------------------------------------------------
    // processTask (via processTaskForBackoffice)
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("processTaskForBackoffice() should publish a RESET event followed by no further events when no other extensions are installed")
    void processTaskForBackoffice_noOtherInstalledExtensions_shouldPublishResetOnly() {
        // given
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(true);
        when(easyExtensionService.getInstalledExtensions()).thenReturn(Collections.emptyList());

        final EasyExtensionTaskModel task = buildTask();

        // when
        processor.processTask(task);

        // then
        final ArgumentCaptor<BackofficeConfigurationUpdateEvent> captor =
                ArgumentCaptor.forClass(BackofficeConfigurationUpdateEvent.class);
        verify(eventService).publishEvent(captor.capture());

        final BackofficeConfigurationUpdateEvent publishedEvent = captor.getValue();
        assertNotNull(publishedEvent, "A RESET event must be published");
        assertEquals(BackofficeConfigurationEventType.RESET, publishedEvent.getEventType(),
                "Published event type must be RESET");
        assertEquals("myExt", publishedEvent.getEasyExtensionId(), "The labels of this extension are removed");
        verify(backofficeComponentsRegistry).uninstall("myExt");
        assertEquals(Set.of("other"), files.getAll().keySet(), "A reset must not bring back the configuration of this extension");
    }

    @Test
    @DisplayName("processTaskForBackoffice() should skip backoffice processing when backoffice is not available")
    void processTaskForBackoffice_backofficeNotAvailable_shouldSkipProcessing() {
        // given
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(false);

        // only task.getLocalEvent() and task.getType() are accessed in the else-branch
        final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);
        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        when(task.getLocalEvent()).thenReturn(localEvent);
        when(task.getType()).thenReturn(EasyExtensionTaskType.BACKOFFICECONFIGUNINSTALL);

        // when
        processor.processTask(task);

        // then
        verifyNoInteractions(eventService);
        verifyNoInteractions(easyExtensionService);
    }

    @Test
    @DisplayName("processTaskForBackoffice() should NOT process the uninstalled extension itself when iterating installed extensions")
    void processTaskForBackoffice_shouldSkipUninstalledExtension() {
        // given
        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(true);

        // A single installed extension that is the same as the one being uninstalled
        final EasyRepositoryModel sameRepo = mock(EasyRepositoryModel.class);
        when(sameRepo.getCode()).thenReturn("myRepo");
        final EasyExtensionModel sameExt = mock(EasyExtensionModel.class);
        when(sameExt.getId()).thenReturn("myExt");
        when(sameExt.getRepository()).thenReturn(sameRepo);
        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of(sameExt));

        final EasyExtensionTaskModel task = buildTask();

        // when
        processor.processTask(task);

        // then - only the reset event is published, no update event for the same extension
        verify(eventService, times(1)).publishEvent(any(BackofficeConfigurationUpdateEvent.class));
        final ArgumentCaptor<BackofficeConfigurationUpdateEvent> captor =
                ArgumentCaptor.forClass(BackofficeConfigurationUpdateEvent.class);
        verify(eventService).publishEvent(captor.capture());
        assertEquals(BackofficeConfigurationEventType.RESET, captor.getValue().getEventType(),
                "Only the RESET event should have been published");
    }

    @Test
    @DisplayName("processTaskForBackoffice() should load the configuration of the other extensions from their own directory")
    void processTaskForBackoffice_otherExtension_readsItsOwnDirectory(@TempDir final Path directory) throws IOException {
        final Path configuration = directory.resolve("other/src/main/resources/backoffice/other-backoffice-config.xml");
        Files.createDirectories(configuration.getParent());
        Files.writeString(configuration, "<config/>");
        // The directory of the uninstalled extension has a configuration too. It must not come back.
        final Path uninstalled = directory.resolve("myExt/src/main/resources/backoffice/my-backoffice-config.xml");
        Files.createDirectories(uninstalled.getParent());
        Files.writeString(uninstalled, "<config/>");

        when(backofficeEasyExtensionTaskUtil.isBackofficeContextAvailable()).thenReturn(true);
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        when(repository.getCode()).thenReturn("myRepo");
        final EasyExtensionModel other = mock(EasyExtensionModel.class);
        when(other.getId()).thenReturn("other");
        when(other.getRepository()).thenReturn(repository);
        when(other.getGroovyMainPath()).thenReturn("src/main/groovy");
        when(easyExtensionService.getInstalledExtensions()).thenReturn(List.of(other));
        final EasyHelper easyHelper = mock(EasyHelper.class);
        when(easyHelper.getInstallationDirectory(other)).thenReturn(directory.resolve("other").toString());
        lenient().when(easyHelper.getInstallationDirectory(any(EasyEventModel.class))).thenReturn(directory.resolve("myExt").toString());
        processor.setEasyHelper(easyHelper);

        processor.processTask(buildTask());

        final ArgumentCaptor<BackofficeConfigurationUpdateEvent> captor =
                ArgumentCaptor.forClass(BackofficeConfigurationUpdateEvent.class);
        verify(eventService, times(2)).publishEvent(captor.capture());
        assertEquals(configuration.toString(), captor.getAllValues().get(1).getConfigurationPath());
    }
}

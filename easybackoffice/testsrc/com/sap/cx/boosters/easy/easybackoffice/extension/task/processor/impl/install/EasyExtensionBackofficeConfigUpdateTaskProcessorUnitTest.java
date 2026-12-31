/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.extension.task.processor.impl.install;

import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.helper.EasyHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsRegistry;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeConfigurationFiles;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.enums.BackofficeConfigurationEventType;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.BackofficeEasyExtensionTaskUtil;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.event.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyExtensionBackofficeConfigUpdateTaskProcessor}.
 */
@UnitTest
@DisplayName("EasyExtensionBackofficeConfigUpdateTaskProcessor Unit Tests")
class EasyExtensionBackofficeConfigUpdateTaskProcessorUnitTest {

    @TempDir
    Path directory;

    private final EasyExtensionBackofficeConfigUpdateTaskProcessor processor = new EasyExtensionBackofficeConfigUpdateTaskProcessor();

    private final BackofficeComponentsRegistry registry = mock(BackofficeComponentsRegistry.class);

    private final BackofficeConfigurationFiles files = new BackofficeConfigurationFiles();

    private final EventService eventService = mock(EventService.class);

    private final EasyExtensionTaskModel task = mock(EasyExtensionTaskModel.class);

    private final EasyEventModel event = mock(EasyEventModel.class);

    private Path backoffice;

    @BeforeEach
    void setUp() throws IOException {
        final EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        final EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(extension.getId()).thenReturn("first");
        when(extension.getRepository()).thenReturn(repository);
        when(extension.getGroovyMainPath()).thenReturn("src/main/groovy");
        when(event.getExtension()).thenReturn(extension);
        when(event.getRepository()).thenReturn(repository);
        final EasyLocalEventModel localEvent = mock(EasyLocalEventModel.class);
        when(localEvent.getGlobalEvent()).thenReturn(event);
        when(task.getLocalEvent()).thenReturn(localEvent);
        final EasyHelper easyHelper = mock(EasyHelper.class);
        when(easyHelper.getInstallationDirectory(event)).thenReturn(directory.toString());
        final BackofficeEasyExtensionTaskUtil util = mock(BackofficeEasyExtensionTaskUtil.class);
        when(util.isBackofficeContextAvailable()).thenReturn(true);
        processor.setBackofficeEasyExtensionTaskUtil(util);
        processor.setEasyHelper(easyHelper);
        processor.setEasyLogger(mock(EasyLogger.class));
        processor.setEventService(eventService);
        processor.setBackofficeComponentsRegistry(registry);
        processor.setBackofficeConfigurationFiles(files);
        backoffice = Files.createDirectories(directory.resolve("src/main/resources/backoffice"));
    }

    private BackofficeConfigurationUpdateEvent publishedEvent() {
        final ArgumentCaptor<BackofficeConfigurationUpdateEvent> events = ArgumentCaptor.forClass(BackofficeConfigurationUpdateEvent.class);
        verify(eventService).publishEvent(events.capture());
        return events.getValue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("the components are installed before the configuration, and the tree is not checked at a startup")
    void componentsComeFirst(final boolean startup) throws IOException {
        Files.writeString(backoffice.resolve("first-backoffice-config.xml"), "<config/>");
        when(event.getStartup()).thenReturn(startup);

        processor.processTask(task);

        final InOrder order = inOrder(registry, eventService);
        order.verify(registry).install(new BackofficeComponentsSource("first", backoffice, directory.resolve("src/main/backoffice"), directory.resolve("src/main/groovy")), !startup);
        order.verify(eventService).publishEvent(any(BackofficeConfigurationUpdateEvent.class));
        assertEquals(startup ? BackofficeConfigurationEventType.RESTORE : BackofficeConfigurationEventType.UPDATE, publishedEvent().getEventType());
        assertEquals(Map.of("first", List.of(backoffice.resolve("first-backoffice-config.xml"))), files.getAll());
    }

    @Test
    @DisplayName("an error in a component stops the task before the configuration is changed")
    void errorInComponentKeepsConfiguration() throws IOException {
        Files.writeString(backoffice.resolve("first-backoffice-config.xml"), "<config/>");
        when(registry.install(any(), anyBoolean())).thenThrow(new IllegalStateException("broken"));

        assertThrows(IllegalStateException.class, () -> processor.processTask(task));

        verifyNoInteractions(eventService);
    }

    @Test
    @DisplayName("labels are loaded without a configuration too, for example for the name of a perspective")
    void labelsWithoutConfiguration() {
        processor.processTask(task);

        final BackofficeConfigurationUpdateEvent published = publishedEvent();
        assertEquals(BackofficeConfigurationEventType.LOAD_LABELS, published.getEventType());
        assertEquals("first", published.getEasyExtensionId());
        assertEquals(backoffice, Path.of(published.getConfigurationPath()).getParent());
    }

}

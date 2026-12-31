/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.components.impl;

import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsInstaller;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Unit tests for {@link DefaultBackofficeComponentsRegistry}.
 */
@UnitTest
@DisplayName("DefaultBackofficeComponentsRegistry Unit Tests")
class DefaultBackofficeComponentsRegistryTest {

    @TempDir
    Path directory;

    private DefaultBackofficeComponentsRegistry registry;

    private BackofficeComponentsInstaller installer;

    @BeforeEach
    void setUp() {
        registry = new DefaultBackofficeComponentsRegistry();
        installer = mock(BackofficeComponentsInstaller.class);
    }

    private BackofficeComponentsSource source(final String extensionId, final String... files) throws IOException {
        final Path main = directory.resolve(extensionId);
        for (final String file : files) {
            Files.createDirectories(main.resolve(file).getParent());
            Files.writeString(main.resolve(file), "");
        }
        return new BackofficeComponentsSource(extensionId, main.resolve("resources/backoffice"), main.resolve("backoffice"), main.resolve("groovy"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"resources/backoffice/widgets/greeting/definition.xml", "resources/backoffice/first-backoffice-widgets.xml", "backoffice/org/example/Greeting.groovy"})
    @DisplayName("install() passes on an extension that has any kind of component")
    void installsEachKindOfComponent(final String file) throws IOException {
        registry.connect(installer);
        final BackofficeComponentsSource source = source("first", file);

        assertTrue(registry.install(source, true));

        verify(installer).install(source, true);
    }

    @Test
    @DisplayName("install() ignores an extension that only has a configuration")
    void ignoresExtensionWithoutComponents() throws IOException {
        registry.connect(installer);

        assertFalse(registry.install(source("first", "resources/backoffice/first-backoffice-config.xml", "groovy/Any.groovy"), true));

        verify(installer, never()).install(any(), anyBoolean());
    }

    @Test
    @DisplayName("install() removes the components of the last version if the new one has none")
    void newVersionWithoutComponents() throws IOException {
        registry.connect(installer);
        registry.install(source("first", "backoffice/Greeting.groovy"), true);

        assertFalse(registry.install(new BackofficeComponentsSource("first", directory.resolve("none"), directory.resolve("none"), directory.resolve("none")), true));

        verify(installer).uninstall("first");
    }

    @Test
    @DisplayName("connect() installs what was registered before, in the same order")
    void connectInstallsAll() throws IOException {
        final BackofficeComponentsSource first = source("first", "backoffice/A.groovy");
        final BackofficeComponentsSource second = source("second", "backoffice/B.groovy");
        registry.install(first, false);
        registry.install(second, false);
        registry.install(first, false);

        registry.connect(installer);

        verify(installer).installAll(List.of(first, second));
    }

    @Test
    @DisplayName("a version with an error is not registered, so a restarted Backoffice gets the last one")
    void failedVersionIsForgotten() throws IOException {
        registry.connect(installer);
        final BackofficeComponentsSource first = source("first", "backoffice/A.groovy");
        registry.install(first, true);
        final BackofficeComponentsSource broken = new BackofficeComponentsSource("first", first.resourceDirectory(), first.classesDirectory(), directory);
        doThrow(new IllegalStateException("broken")).when(installer).install(broken, true);
        final long generation = registry.getGeneration();

        assertThrows(IllegalStateException.class, () -> registry.install(broken, true));

        assertEquals(generation, registry.getGeneration(), "Nothing has changed for the users");
        final BackofficeComponentsInstaller next = mock(BackofficeComponentsInstaller.class);
        registry.connect(next);
        verify(next).installAll(List.of(first));
    }

    @Test
    @DisplayName("the generation changes only after the components, so no page keeps old widgets with the new number")
    void generationChangesLast() throws IOException {
        registry.connect(installer);
        final long before = registry.getGeneration();
        doAnswer(call -> {
            assertEquals(before, registry.getGeneration());
            return null;
        }).when(installer).install(any(), anyBoolean());
        registry.install(source("first", "backoffice/A.groovy"), true);

        final long installed = registry.getGeneration();
        assertNotEquals(before, installed);
        doAnswer(call -> {
            assertEquals(installed, registry.getGeneration());
            return null;
        }).when(installer).uninstall(anyString());
        assertTrue(registry.uninstall("first"));

        assertNotEquals(installed, registry.getGeneration());
    }

    @Test
    @DisplayName("uninstall() ignores an extension without components")
    void uninstallUnknown() {
        assertFalse(registry.uninstall("first"));
    }

    @Test
    @DisplayName("disconnect() of an old Backoffice does not remove the new one")
    void disconnectOnlyTheOwnInstaller() throws IOException {
        final BackofficeComponentsInstaller old = mock(BackofficeComponentsInstaller.class);
        registry.connect(old);
        registry.connect(installer);
        registry.disconnect(old);
        final BackofficeComponentsSource source = source("first", "backoffice/A.groovy");
        registry.install(source, true);
        verify(installer).install(source, true);

        registry.disconnect(installer);
        registry.uninstall("first");
        verify(installer, never()).uninstall("first");
    }

    @Test
    @DisplayName("without a Backoffice nothing fails")
    void withoutBackoffice() throws IOException {
        assertTrue(registry.install(source("first", "backoffice/A.groovy"), true));
        assertTrue(registry.uninstall("first"));
        verifyNoInteractions(installer);
    }

}

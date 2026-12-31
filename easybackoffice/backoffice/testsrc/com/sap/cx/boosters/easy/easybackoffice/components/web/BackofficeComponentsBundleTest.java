/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import de.hybris.bootstrap.annotations.UnitTest;
import groovy.lang.GroovyClassLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link BackofficeComponentsBundle} and {@link BackofficeComponentsClassLoader}.
 */
@UnitTest
@DisplayName("BackofficeComponentsBundle Unit Tests")
class BackofficeComponentsBundleTest {

    @TempDir
    Path directory;

    private Path write(final String file, final String content) throws IOException {
        final Path path = directory.resolve(file);
        Files.createDirectories(path.getParent());
        return Files.writeString(path, content);
    }

    private BackofficeComponentsBundle bundle() throws IOException {
        Files.createDirectories(directory.resolve("groovy"));
        // It stays open, because a class of it is loaded when it is used for the first time
        final GroovyClassLoader shared = new GroovyClassLoader(getClass().getClassLoader());
        shared.addClasspath(directory.resolve("groovy").toString());
        return new BackofficeComponentsBundle(new BackofficeComponentsSource("my ext", directory.resolve("resources"), directory.resolve("classes"), directory.resolve("groovy")),
                getClass().getClassLoader(), shared);
    }

    @Test
    @DisplayName("the address of the files changes with their content, and only then")
    void addressOfVersion() throws IOException {
        write("resources/widgets/greeting/greeting.zul", "<widget/>");
        final String first = bundle().getRootPath();
        assertEquals(first, bundle().getRootPath());
        assertTrue(first.matches("cockpitng/easy/my_ext/[0-9a-f]{16}/"), first);

        write("resources/widgets/greeting/greeting.zul", "<widget sclass='new'/>");
        assertNotEquals(first, bundle().getRootPath());
    }

    @Test
    @DisplayName("each folder with a definition is a component")
    void componentPaths() throws IOException {
        write("resources/widgets/b/definition.xml", "");
        write("resources/widgets/actions/a/definition.xml", "");
        write("resources/widgets/images/logo.svg", "");
        final BackofficeComponentsBundle bundle = bundle();

        assertEquals(List.of(bundle.getRootPath() + "actions/a", bundle.getRootPath() + "b"), bundle.getComponentPaths());
    }

    @Test
    @DisplayName("only files of the widgets folder are found")
    void findsOnlyOwnFiles() throws IOException {
        write("secret.txt", "secret");
        write("resources/secret.txt", "secret");
        final Path image = write("resources/widgets/greeting/images/wave.svg", "<svg/>");
        Files.createSymbolicLink(directory.resolve("resources/widgets/link.txt"), directory.resolve("secret.txt"));
        final BackofficeComponentsBundle bundle = bundle();
        final String root = bundle.getRootPath();

        assertEquals(image.toAbsolutePath(), bundle.findFile(root + "greeting/images/wave.svg"));
        assertEquals(image.toAbsolutePath(), bundle.findFile("/" + root + "greeting/images/wave.svg"));
        assertNull(bundle.findFile(root + "../secret.txt"));
        assertNull(bundle.findFile(root + "greeting/../../secret.txt"));
        assertNull(bundle.findFile(root + "/" + directory.resolve("secret.txt")));
        assertNull(bundle.findFile(root + "link.txt"));
        assertNull(bundle.findFile(root + "greeting"));
        assertNull(bundle.findFile(root + "bad\0name"));
        assertNull(bundle.findFile("cockpitng/easy/my_ext/0000000000000000/greeting/images/wave.svg"));
    }

    @Test
    @DisplayName("classes can use each other, the Backoffice and the shared classes of the extension")
    void compilesClasses() throws Exception {
        write("groovy/org/example/Shared.groovy", "package org.example\nclass Shared { String text() { 'shared' } }");
        write("classes/org/example/First.groovy", "package org.example\nclass First extends Second { }");
        write("classes/org/example/Second.groovy", "package org.example\nclass Second extends com.hybris.cockpitng.util.DefaultWidgetController { String text() { new Shared().text() } }");
        final BackofficeComponentsClassLoader classLoader = bundle().getClassLoader();

        final Class<?> type = classLoader.loadClass("org.example.First");

        assertSame(classLoader, type.getClassLoader());
        assertSame(classLoader, type.getSuperclass().getClassLoader());
        assertEquals("shared", type.getMethod("text").invoke(type.getDeclaredConstructor().newInstance()));
        assertNotSame(type, bundle().getClassLoader().loadClass("org.example.First"), "Each version has classes of its own");
    }

    @Test
    @DisplayName("an error in a class names the extension, the file and the line")
    void compilationError() throws IOException {
        write("classes/org/example/Broken.groovy", "package org.example\n\nclass Broken extends Unknown { }");

        final String message = assertThrows(BackofficeComponentsException.class, this::bundle).getMessage();

        assertTrue(message.contains("my ext") && message.contains("Broken.groovy: 3") && message.contains("Unknown"), message);
    }

    @Test
    @DisplayName("an extension without any files is no problem")
    void withoutFiles() throws IOException {
        final BackofficeComponentsBundle bundle = bundle();
        assertNotNull(bundle.getClassLoader());
        assertTrue(bundle.getComponentPaths().isEmpty() && bundle.getWidgetTreeChanges().isEmpty());
    }

}

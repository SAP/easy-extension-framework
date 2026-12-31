/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.persistence.packaging.CockpitResourceLoader;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyComponentsResourceLoader}.
 */
@UnitTest
@DisplayName("EasyComponentsResourceLoader Unit Tests")
class EasyComponentsResourceLoaderTest {

    @TempDir
    Path directory;

    private final EasyComponentsResourceLoader loader = new EasyComponentsResourceLoader();

    private String root;

    @BeforeEach
    void setUp() throws IOException {
        final Path widget = Files.createDirectories(directory.resolve("widgets/greeting"));
        for (final String name : List.of("greeting.css", "greeting.zul", "definition.xml", "labels.properties", "Any.GROOVY")) {
            Files.writeString(widget.resolve(name), name);
        }
        final BackofficeComponentsBundle bundle = new BackofficeComponentsBundle(new BackofficeComponentsSource("first", directory, directory.resolve("none"), directory.resolve("none")),
                getClass().getClassLoader(), getClass().getClassLoader());
        final EasyBackofficeComponents components = mock(EasyBackofficeComponents.class);
        when(components.getBundles()).thenReturn(List.of(bundle));
        loader.setEasyBackofficeComponents(components);
        root = bundle.getRootPath().substring("cockpitng/".length());
    }

    @Test
    @DisplayName("finds a file with each way to write its path")
    void findsFile() throws IOException {
        for (final String prefix : List.of("", "/", "cockpitng/", "/cockpitng/")) {
            assertTrue(loader.hasResource(prefix + root + "greeting/greeting.css"), prefix);
            assertEquals("greeting.css", read(loader.getResourceAsStream(prefix + root + "greeting/greeting.css")));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"greeting.zul", "definition.xml", "labels.properties", "Any.GROOVY"})
    @DisplayName("the browser gets no file that describes how a widget works, the server does")
    void internalFiles(final String name) throws IOException {
        assertFalse(loader.hasResource("/" + root + "greeting/" + name));
        assertNull(loader.getResourceAsStream("/" + root + "greeting/" + name));
        assertEquals(name, read(loader.getViewResourceAsStream("/" + root + "greeting/" + name)));
    }

    @Test
    @DisplayName("all other files come from the loader that was there before")
    void delegates() throws IOException {
        assertNull(loader.getViewResourceAsStream("/widgets/other.zul"));
        final CockpitResourceLoader delegate = mock(CockpitResourceLoader.class);
        when(delegate.getViewResourceAsStream("/widgets/other.zul")).thenReturn(new ByteArrayInputStream("other".getBytes(StandardCharsets.UTF_8)));
        when(delegate.hasResource("/widgets/other.css")).thenReturn(true);
        loader.setDelegate(delegate);

        assertEquals("other", read(loader.getViewResourceAsStream("/widgets/other.zul")));
        assertTrue(loader.hasResource("/widgets/other.css"));
    }

    private static String read(final InputStream stream) throws IOException {
        try (stream) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

}

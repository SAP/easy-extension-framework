/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.impl;

import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsInstaller;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsRegistry;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Default implementation of {@link BackofficeComponentsRegistry}. All changes run one after the other.
 */
public class DefaultBackofficeComponentsRegistry implements BackofficeComponentsRegistry {

    public static final String WIDGETS_DIRECTORY = "widgets";

    public static final String WIDGETS_FILE_SUFFIX = "-backoffice-widgets.xml";

    private static final Logger LOG = LoggerFactory.getLogger(DefaultBackofficeComponentsRegistry.class);

    /** An update keeps the place of the extension, so the extensions that it requires always come first */
    private final Map<String, BackofficeComponentsSource> sources = new LinkedHashMap<>();

    private BackofficeComponentsInstaller installer;

    private volatile long generation;

    @Override
    public synchronized boolean install(final BackofficeComponentsSource source, final boolean checkWidgetTree) {
        if (!hasComponents(source)) {
            // The last version can have had some
            this.uninstall(source.extensionId());
            return false;
        }
        if (installer == null) {
            LOG.info("The Backoffice is not started yet. It gets the components of easy extension '{}' then.", source.extensionId());
        } else {
            installer.install(source, checkWidgetTree);
        }
        sources.put(source.extensionId(), source);
        generation++;
        return true;
    }

    @Override
    public synchronized boolean uninstall(final String extensionId) {
        if (sources.remove(extensionId) == null) {
            return false;
        }
        try {
            if (installer != null) {
                installer.uninstall(extensionId);
            }
        } finally {
            // Last, because a page that is loaded with this number must not show the old widgets
            generation++;
        }
        return true;
    }

    @Override
    public synchronized void connect(final BackofficeComponentsInstaller newInstaller) {
        installer = newInstaller;
        newInstaller.installAll(List.copyOf(sources.values()));
        generation++;
    }

    @Override
    public synchronized void disconnect(final BackofficeComponentsInstaller oldInstaller) {
        // The new context can be there before the old one is closed
        if (installer == oldInstaller) {
            installer = null;
        }
    }

    @Override
    public long getGeneration() {
        return generation;
    }

    private static boolean hasComponents(final BackofficeComponentsSource source) {
        return Files.isDirectory(source.resourceDirectory().resolve(WIDGETS_DIRECTORY))
                || contains(source.resourceDirectory(), 1, path -> path.getFileName().toString().endsWith(WIDGETS_FILE_SUFFIX))
                || contains(source.classesDirectory(), Integer.MAX_VALUE, path -> path.getFileName().toString().endsWith(".groovy"));
    }

    private static boolean contains(final Path directory, final int depth, final Predicate<Path> condition) {
        if (!Files.isDirectory(directory)) {
            return false;
        }
        try (Stream<Path> paths = Files.walk(directory, depth)) {
            return paths.filter(Files::isRegularFile).anyMatch(condition);
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

}

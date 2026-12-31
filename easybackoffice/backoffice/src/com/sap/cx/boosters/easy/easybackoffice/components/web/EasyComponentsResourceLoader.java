/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.persistence.packaging.CockpitResourceLoader;
import com.hybris.cockpitng.core.persistence.packaging.WidgetJarLibInfo;
import com.hybris.cockpitng.core.persistence.packaging.impl.AbstractCockpitResourceReader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Reads the views, images, styles and other files of the widgets in easy extensions.
 */
public class EasyComponentsResourceLoader extends AbstractCockpitResourceReader {

    /** They describe how a widget works. The browser never needs them. */
    private static final Set<String> INTERNAL_TYPES = Set.of("xml", "zul", "groovy", "properties");

    private static final String FOLDER = "/cockpitng/";

    private EasyBackofficeComponents easyBackofficeComponents;

    private CockpitResourceLoader delegate;

    /** For the server, which draws the page */
    @Override
    public InputStream getViewResourceAsStream(final String path) {
        final Path file = this.findFile(path);
        if (file != null) {
            return open(file);
        }
        return delegate == null ? null : delegate.getViewResourceAsStream(path);
    }

    /** For the browser */
    @Override
    public InputStream getResourceAsStream(final String path) {
        final Path file = this.findFile(path);
        if (file != null) {
            return isInternal(file) ? null : open(file);
        }
        return delegate == null ? null : delegate.getResourceAsStream(path);
    }

    @Override
    public InputStream getResourceAsStream(final WidgetJarLibInfo jarLibInfo, final String path) {
        if (jarLibInfo == null) {
            return this.getResourceAsStream(path);
        }
        return delegate == null ? null : delegate.getResourceAsStream(jarLibInfo, path);
    }

    @Override
    public boolean hasResource(final String path) {
        final Path file = this.findFile(path);
        return file != null ? !isInternal(file) : delegate != null && delegate.hasResource(path);
    }

    private Path findFile(final String path) {
        if (path == null || !path.contains("easy/")) {
            return null;
        }
        String name = path.startsWith("/") ? path : "/" + path;
        while (name.startsWith(FOLDER)) {
            name = name.substring(FOLDER.length() - 1);
        }
        final String resourcePath = FOLDER.substring(1, FOLDER.length() - 1) + name;
        return easyBackofficeComponents.getBundles().stream().map(bundle -> bundle.findFile(resourcePath)).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private static boolean isInternal(final Path file) {
        final String name = file.getFileName().toString();
        return INTERNAL_TYPES.contains(name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
    }

    private InputStream open(final Path file) {
        try {
            return Files.newInputStream(file);
        } catch (final IOException exception) {
            LOG.error("The file {} can't be read", file, exception);
            return null;
        }
    }

    public void setEasyBackofficeComponents(final EasyBackofficeComponents easyBackofficeComponents) {
        this.easyBackofficeComponents = easyBackofficeComponents;
    }

    /**
     * @param delegate the loader that this one replaces, for all other files. It can be null.
     */
    public void setDelegate(final CockpitResourceLoader delegate) {
        this.delegate = delegate;
    }

}

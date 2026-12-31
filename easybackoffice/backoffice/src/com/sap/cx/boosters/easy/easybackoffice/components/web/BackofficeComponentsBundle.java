/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.AbstractCockpitComponentDefinition;
import com.hybris.cockpitng.core.persistence.impl.jaxb.Widget;
import com.hybris.cockpitng.core.persistence.impl.jaxb.Widgets;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import com.sap.cx.boosters.easy.easybackoffice.components.impl.DefaultBackofficeComponentsRegistry;
import org.codehaus.groovy.control.CompilationFailedException;
import org.springframework.beans.factory.config.BeanDefinition;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * One version of the Backoffice components of an easy extension: its classes, definitions, beans, files and changes of the widget tree. Another version is
 * another object, so everything of a version comes and goes together.
 */
public class BackofficeComponentsBundle {

    /** The Backoffice looks for the files of its components below <code>cockpitng</code> */
    static final String PATH_PREFIX = "cockpitng/easy/";

    static final String DEFINITION_FILE = "definition.xml";

    private static final int VERSION_LENGTH = 16;

    private final String extensionId;

    private final Path widgetsDirectory;

    private final String rootPath;

    private final BackofficeComponentsClassLoader classLoader;

    private final List<WidgetTreeChanges> widgetTreeChanges;

    private final Map<String, Object> cachedComponents = new ConcurrentHashMap<>();

    private Map<String, AbstractCockpitComponentDefinition> definitions = Map.of();

    private Map<String, BeanDefinition> beanDefinitions = Map.of();

    /**
     * Compiles the classes and reads the files.
     *
     * @throws BackofficeComponentsException if there is an error in them
     */
    public BackofficeComponentsBundle(final BackofficeComponentsSource source, final ClassLoader backofficeClassLoader, final ClassLoader extensionClassLoader) {
        this.extensionId = source.extensionId();
        this.widgetsDirectory = source.resourceDirectory().resolve(DefaultBackofficeComponentsRegistry.WIDGETS_DIRECTORY).toAbsolutePath().normalize();
        try {
            // A new version gets a new address. So no cache, on the server or in a browser, can show a file of the old one.
            this.rootPath = PATH_PREFIX + extensionId.replaceAll("[^A-Za-z0-9._-]", "_") + "/" + versionOf(widgetsDirectory) + "/";
            this.widgetTreeChanges = filesIn(source.resourceDirectory(), 1).stream()
                    .filter(file -> file.getFileName().toString().endsWith(DefaultBackofficeComponentsRegistry.WIDGETS_FILE_SUFFIX))
                    .map(WidgetTreeChanges::new).toList();
            this.classLoader = new BackofficeComponentsClassLoader(backofficeClassLoader, extensionClassLoader, this::findFile);
            this.classLoader.compile(filesIn(source.classesDirectory(), Integer.MAX_VALUE).stream()
                    .filter(file -> file.getFileName().toString().endsWith(".groovy")).toList());
        } catch (final IOException exception) {
            throw new BackofficeComponentsException(String.format("The files of extension '%s' can't be read: %s", extensionId, exception.getMessage()), exception);
        } catch (final CompilationFailedException exception) {
            throw new BackofficeComponentsException(String.format("The Backoffice classes of extension '%s' can't be compiled: %s", extensionId, exception.getMessage()), exception);
        }
    }

    public String getExtensionId() {
        return extensionId;
    }

    public BackofficeComponentsClassLoader getClassLoader() {
        return classLoader;
    }

    /**
     * @return the start of the path of all files, with a slash at the end
     */
    public String getRootPath() {
        return rootPath;
    }

    /**
     * @return the paths of the folders with a definition, without a slash at the end
     */
    public List<String> getComponentPaths() {
        try {
            return filesIn(widgetsDirectory, Integer.MAX_VALUE).stream()
                    .filter(file -> DEFINITION_FILE.equals(file.getFileName().toString()))
                    .map(file -> rootPath + relativePath(widgetsDirectory, file.getParent())).toList();
        } catch (final IOException exception) {
            throw new BackofficeComponentsException(String.format("The widgets of extension '%s' can't be read: %s", extensionId, exception.getMessage()), exception);
        }
    }

    /**
     * Finds a file of the <code>widgets</code> folder.
     *
     * @param resourcePath the path, with or without a slash at the start
     * @return the file, or null if it isn't there or isn't in this folder
     */
    public Path findFile(final String resourcePath) {
        final String path = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        if (!path.startsWith(rootPath)) {
            return null;
        }
        try {
            final Path file = widgetsDirectory.resolve(path.substring(rootPath.length())).normalize();
            // The second check is for links
            return file.startsWith(widgetsDirectory) && Files.isRegularFile(file) && file.toRealPath().startsWith(widgetsDirectory.toRealPath()) ? file : null;
        } catch (final InvalidPathException | IOException exception) {
            return null;
        }
    }

    public Map<String, AbstractCockpitComponentDefinition> getDefinitions() {
        return definitions;
    }

    void setDefinitions(final Map<String, AbstractCockpitComponentDefinition> definitions) {
        this.definitions = definitions;
    }

    /**
     * @return the beans for the context of the Backoffice by their names
     */
    public Map<String, BeanDefinition> getBeanDefinitions() {
        return beanDefinitions;
    }

    void setBeanDefinitions(final Map<String, BeanDefinition> beanDefinitions) {
        this.beanDefinitions = beanDefinitions;
    }

    public List<WidgetTreeChanges> getWidgetTreeChanges() {
        return widgetTreeChanges;
    }

    /**
     * Visits all widgets that this extension adds to the tree.
     */
    void forEachWidget(final Consumer<Widget> visitor) {
        for (final WidgetTreeChanges changes : widgetTreeChanges) {
            final Widgets widgets = changes.read();
            widgets.getWidgetExtension().forEach(extension -> WidgetTreeChanges.forEach(extension.getWidget(), visitor));
        }
    }

    /** Actions and their renderers have one instance for all users. It must not outlive its version. */
    Map<String, Object> getCachedComponents() {
        return cachedComponents;
    }

    private static List<Path> filesIn(final Path directory, final int depth) throws IOException {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(directory, depth)) {
            // The same order on each node
            return files.filter(Files::isRegularFile).sorted((first, second) -> relativePath(directory, first).compareTo(relativePath(directory, second))).toList();
        }
    }

    private static String relativePath(final Path directory, final Path file) {
        return directory.relativize(file).toString().replace('\\', '/');
    }

    private static String versionOf(final Path directory) throws IOException {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            final Map<String, byte[]> contents = new LinkedHashMap<>();
            for (final Path file : filesIn(directory, Integer.MAX_VALUE)) {
                contents.put(relativePath(directory, file), Files.readAllBytes(file));
            }
            contents.forEach((name, content) -> {
                digest.update((name + '\n' + content.length + '\n').getBytes(StandardCharsets.UTF_8));
                digest.update(content);
            });
            return HexFormat.of().formatHex(digest.digest()).substring(0, VERSION_LENGTH);
        } catch (final NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

}

/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import groovy.lang.GroovyClassLoader;
import groovy.lang.GroovyCodeSource;
import org.codehaus.groovy.control.CompilationFailedException;
import org.codehaus.groovy.control.CompilationUnit;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.Phases;
import org.codehaus.groovy.tools.GroovyClass;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The classes of one version of an easy extension that use the Backoffice framework. It sees the classes of the Backoffice first, and then those that the
 * extensions have in <code>src/main/groovy</code>. The other way round is not possible, because the Backoffice can be missing or restarted.
 * <p>
 * It also finds the files of the <code>widgets</code> folder, because the Backoffice reads definitions and labels with the class loader of a component.
 */
public class BackofficeComponentsClassLoader extends GroovyClassLoader {

    static {
        registerAsParallelCapable();
    }

    private final ClassLoader extensionClassLoader;

    private final Function<String, Path> files;

    private final Map<String, byte[]> compiled = new ConcurrentHashMap<>();

    /**
     * @param backofficeClassLoader the class loader of the Backoffice
     * @param extensionClassLoader  the class loader of <code>src/main/groovy</code>
     * @param files                 finds a file of the extension by the path of its resource, or returns null
     */
    public BackofficeComponentsClassLoader(final ClassLoader backofficeClassLoader, final ClassLoader extensionClassLoader, final Function<String, Path> files) {
        super(backofficeClassLoader, configuration());
        this.extensionClassLoader = extensionClassLoader;
        this.files = files;
        // Everything is compiled at once. Without this, Groovy looks for a source file for each unknown name.
        this.setResourceLoader(name -> null);
    }

    private static CompilerConfiguration configuration() {
        final CompilerConfiguration configuration = new CompilerConfiguration();
        configuration.setSourceEncoding(StandardCharsets.UTF_8.name());
        configuration.setScriptBaseClass(EasyBackofficeBeansScript.class.getName());
        return configuration;
    }

    /**
     * Compiles the classes and loads each of them, so an error is found now and not when somebody opens the widget.
     *
     * @param sources the Groovy files
     * @throws CompilationFailedException if there is an error, its message names the file and the line
     */
    public void compile(final List<Path> sources) {
        final CompilationUnit unit = new CompilationUnit(configuration(), null, this);
        sources.forEach(source -> unit.addSource(source.toFile()));
        unit.compile(Phases.CLASS_GENERATION);
        for (final GroovyClass type : unit.getClasses()) {
            compiled.put(type.getName(), type.getBytes());
        }
        for (final String name : getCompiledClassNames()) {
            try {
                Class.forName(name, false, this);
            } catch (final ClassNotFoundException exception) {
                throw new BackofficeComponentsException(String.format("The class %s can't be loaded", name), exception);
            }
        }
    }

    public Collection<String> getCompiledClassNames() {
        return new TreeSet<>(compiled.keySet());
    }

    @Override
    public Class<?> loadClass(final String name, final boolean lookupScriptFiles, final boolean preferClassOverScript, final boolean resolve)
            throws ClassNotFoundException {
        return this.loadClass(name, resolve);
    }

    @Override
    protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
        final byte[] bytes = compiled.get(name);
        if (bytes == null) {
            try {
                return this.getParent().loadClass(name);
            } catch (final ClassNotFoundException exception) {
                return extensionClassLoader.loadClass(name);
            }
        }
        synchronized (this.getClassLoadingLock(name)) {
            Class<?> type = this.findLoadedClass(name);
            if (type == null) {
                type = this.defineClass(name, bytes);
            }
            if (resolve) {
                this.resolveClass(type);
            }
            return type;
        }
    }

    @Override
    public Class<?> parseClass(final GroovyCodeSource codeSource) {
        throw new UnsupportedOperationException("All classes of an extension are compiled at once");
    }

    @Override
    public URL getResource(final String name) {
        final Path file = files.apply(name);
        if (file == null) {
            return super.getResource(name);
        }
        try {
            return file.toUri().toURL();
        } catch (final IOException exception) {
            return null;
        }
    }

    @Override
    public InputStream getResourceAsStream(final String name) {
        final Path file = files.apply(name);
        if (file == null) {
            return super.getResourceAsStream(name);
        }
        try {
            return Files.newInputStream(file);
        } catch (final IOException exception) {
            return null;
        }
    }

}

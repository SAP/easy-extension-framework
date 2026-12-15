package com.sap.cx.boosters.easy.core.registry.impl;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import groovy.lang.GroovyClassLoader;
import org.codehaus.groovy.control.BytecodeProcessor;
import org.codehaus.groovy.control.CompilerConfiguration;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

// https://stackoverflow.com/questions/38866473/can-a-class-declared-in-groovy-script-be-accessed-in-javassist

public class EasyGroovyClassLoader extends GroovyClassLoader {

    private Map<String,byte[]> byteCodeStore = new HashMap<>();

    // Tracks the canonical classpath directories added via addClasspath/addURL.
    // Used by removeStaleClasspaths to identify which URLs belong to a given extension
    // so we can close and recreate when swapping flip/flop slots.
    private final Set<String> registeredClasspaths = new LinkedHashSet<>();

    private class ByteCodeStorer implements BytecodeProcessor {

        @Override
        public byte[] processBytecode(String name, byte[] original) {
            byteCodeStore.put(toResourceName(name),original);
            return original;
        }

    }

    public EasyGroovyClassLoader(ClassLoader loader, CompilerConfiguration config) {
        super(loader, config);
        config.setBytecodePostprocessor(new ByteCodeStorer());
    }

    @Override
    public void addClasspath(String path) {
        registeredClasspaths.add(new File(path).getAbsolutePath());
        super.addClasspath(path);
    }

    @Override
    public void addURL(URL url) {
        if (url != null && "file".equals(url.getProtocol())) {
            registeredClasspaths.add(new File(url.getPath()).getAbsolutePath());
        }
        super.addURL(url);
    }

    /**
     * Removes from the tracked classpath registry all entries whose path contains the given
     * extension ID as a path segment, and clears the bytecode store and compiled class cache.
     * Called on uninstall to prevent stale bytecode accumulating across install/uninstall cycles.
     *
     * @param extensionId the extension whose classpath entries should be removed
     */
    public void removeClasspathsForExtension(String extensionId) {
        String segment = File.separator + extensionId + File.separator;
        boolean removed = registeredClasspaths.removeIf(registered -> registered.contains(segment));
        if (removed) {
            byteCodeStore.clear();
            clearCache();
        }
    }

    /**
     * Removes from the tracked classpath registry all entries whose canonical path shares the
     * same parent directory as {@code newPath} (i.e. the sibling flip/flop slot), then calls
     * {@link GroovyClassLoader#clearCache()} so that any compiled classes loaded from those
     * stale paths are discarded before the new path is added.
     *
     * <p>Note: {@link java.net.URLClassLoader} provides no public API to remove URLs from its
     * internal list; the URLs remain registered. However, after {@code clearCache()} the class
     * loader will re-resolve imports from files on disk rather than returning a cached class,
     * so it will compile from {@code newPath} rather than the stale sibling.
     *
     * @param newPath the classpath directory that is about to be added
     */
    public void removeStaleClasspaths(String newPath) {
        File newFile = new File(newPath).getAbsoluteFile();
        File parent = newFile.getParentFile();
        if (parent == null) {
            return;
        }
        boolean removed = registeredClasspaths.removeIf(registered -> {
            File registeredFile = new File(registered).getAbsoluteFile();
            return parent.equals(registeredFile.getParentFile())
                    && !newFile.equals(registeredFile);
        });
        if (removed) {
            // Discard all compiled classes so the classloader re-resolves from the new path
            // rather than returning a cached class compiled from the stale slot.
            clearCache();
        }
    }

    private class BytecodeURLStreamHandler extends URLStreamHandler {

        private byte[] byteCode;

        public BytecodeURLStreamHandler(byte[] byteCode) {
            this.byteCode = byteCode;
        }

        protected URLConnection openConnection(final URL u) {
            return new BytecodeURLConnection(u, byteCode);
        }

    }

    private class BytecodeURLConnection extends URLConnection {

        private byte[] byteCode;

        public BytecodeURLConnection(URL url, byte[] byteCode) {
            super(url);
            this.byteCode = byteCode;
        }

        @Override
        public void connect() throws IOException {}

        @Override
        public InputStream getInputStream() throws IOException {
            return new ByteArrayInputStream(byteCode);
        }

        @Override
        public int getContentLength() {
            return byteCode.length;
        }

    }

    @Override
    public InputStream getResourceAsStream(String name) {
        byte[] bytes;
        if ((bytes = byteCodeStore.get(name)) != null) {
            return new ByteArrayInputStream(bytes);
        } else {
            return super.getResourceAsStream(name);
        }
    }

    @Override
    public URL getResource(String name) {

        var url = super.getResource(name);

        if (url == null) {

            byte[] bytes = byteCodeStore.get(name);
            if (bytes == null) {
                return null;
            }

            try {
                return new URL(null, "file:/GroovyLoaderClassPath/" + toResourceName(name), new BytecodeURLStreamHandler(bytes));
            } catch (MalformedURLException e) {
                throw new EasySystemException(e.getMessage(),e);
            }

        }

        return url;

    }

    private String toResourceName(String className) {
        return className.replace('.', '/') + ".class";
    }

}

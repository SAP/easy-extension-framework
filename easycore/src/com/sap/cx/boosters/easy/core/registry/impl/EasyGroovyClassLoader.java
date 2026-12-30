package com.sap.cx.boosters.easy.core.registry.impl;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import groovy.lang.GroovyClassLoader;
import org.apache.commons.lang3.StringUtils;
import org.codehaus.groovy.control.BytecodeProcessor;
import org.codehaus.groovy.control.CompilerConfiguration;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

// https://stackoverflow.com/questions/38866473/can-a-class-declared-in-groovy-script-be-accessed-in-javassist

public class EasyGroovyClassLoader extends GroovyClassLoader {

    private final Map<String,byte[]> byteCodeStore = new ConcurrentHashMap<>();

    // All directories that were ever added. A URLClassLoader can't remove a URL, so they stay in its list.
    private final Set<Path> classpaths = ConcurrentHashMap.newKeySet();

    // Those of them that belong to a version that is not used any more, see getResource
    private final Set<Path> inactiveClasspaths = ConcurrentHashMap.newKeySet();

    private class ByteCodeStorer implements BytecodeProcessor {

        @Override
        public byte[] processBytecode(final String name, final byte[] original) {
            byteCodeStore.put(toResourceName(name),original);
            return original;
        }

    }

    public EasyGroovyClassLoader(final ClassLoader loader, final CompilerConfiguration config) {
        super(loader, config);
        config.setBytecodePostprocessor(new ByteCodeStorer());
    }

    @Override
    public void addClasspath(final String path) {
        this.activate(new File(path).toPath());
        super.addClasspath(path);
    }

    @Override
    public void addURL(final URL url) {
        final Path path = toPath(url);
        if (path != null) {
            this.activate(path);
        }
        super.addURL(url);
    }

    private void activate(final Path path) {
        final Path classpath = path.toAbsolutePath().normalize();
        classpaths.add(classpath);
        inactiveClasspaths.remove(classpath);
    }

    /**
     * Forgets the compiled classes of an extension, so that they are compiled again from the directory that is added
     * next. The classes of other extensions are kept: their beans and models use them, and a class that is loaded
     * twice is not the same class.
     * <p>
     * The directories of the extension become inactive until they are added again.
     *
     * @param extensionId the extension, which is also a segment of the paths of its directories
     */
    public synchronized void removeClasspathsForExtension(final String extensionId) {
        final Path segment = Path.of(extensionId);
        final Set<Path> directories = classpaths.stream()
                .filter(classpath -> StreamSupport.stream(classpath.spliterator(), false).anyMatch(segment::equals))
                .collect(Collectors.toSet());
        if (directories.isEmpty()) {
            return;
        }
        inactiveClasspaths.addAll(directories);
        for (final Class<?> clazz : getLoadedClasses()) {
            if (isLoadedFrom(clazz, directories)) {
                removeClassCacheEntry(clazz.getName());
                byteCodeStore.remove(toResourceName(clazz.getName()));
            }
        }
        // Only the scripts, such as EasyBeans.groovy. They are parsed once for each installation.
        sourceCache.clear();
    }

    private boolean isLoadedFrom(final Class<?> clazz, final Set<Path> directories) {
        final CodeSource codeSource = clazz.getProtectionDomain().getCodeSource();
        final Path location = codeSource == null ? null : toPath(codeSource.getLocation());
        if (location != null && directories.stream().anyMatch(location::startsWith)) {
            return true;
        }
        // A class that was compiled together with the script of another extension has the location of that script
        final String source = StringUtils.substringBefore(clazz.getName(), "$").replace('.', '/') + ".groovy";
        return directories.stream().anyMatch(directory -> Files.exists(directory.resolve(source)));
    }

    private static Path toPath(final URL url) {
        if (url == null || !"file".equals(url.getProtocol())) {
            return null;
        }
        try {
            return Path.of(url.toURI()).toAbsolutePath().normalize();
        } catch (final URISyntaxException | IllegalArgumentException exception) {
            return new File(url.getPath()).toPath().toAbsolutePath().normalize();
        }
    }

    private boolean isInactive(final URL url) {
        if (inactiveClasspaths.isEmpty()) {
            return false;
        }
        final Path path = toPath(url);
        return path != null && inactiveClasspaths.stream().anyMatch(path::startsWith);
    }

    /**
     * Finds a resource, and prefers active directories. The old directory of an updated extension comes first in the
     * list of the URLs. It is still used for what no active directory has, because the old version stays in use if the
     * update fails.
     */
    private URL findPreferredResource(final String name) {
        final URL first = super.getResource(name);
        if (!isInactive(first)) {
            return first;
        }
        try {
            return Collections.list(super.getResources(name)).stream().filter(url -> !isInactive(url)).findFirst().orElse(first);
        } catch (final IOException exception) {
            throw new EasySystemException(exception.getMessage(), exception);
        }
    }

    private class BytecodeURLStreamHandler extends URLStreamHandler {

        private final byte[] byteCode;

        public BytecodeURLStreamHandler(final byte[] byteCode) {
            this.byteCode = byteCode;
        }

        protected URLConnection openConnection(final URL url) {
            return new BytecodeURLConnection(url, byteCode);
        }

    }

    private class BytecodeURLConnection extends URLConnection {

        private final byte[] byteCode;

        public BytecodeURLConnection(final URL url, final byte[] byteCode) {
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
    public InputStream getResourceAsStream(final String name) {
        byte[] bytes;
        if ((bytes = byteCodeStore.get(name)) != null) {
            return new ByteArrayInputStream(bytes);
        } else {
            return super.getResourceAsStream(name);
        }
    }

    @Override
    public URL getResource(final String name) {

        final var url = this.findPreferredResource(name);

        if (url == null) {

            final byte[] bytes = byteCodeStore.get(name);
            if (bytes == null) {
                return null;
            }

            try {
                return new URL(null, toAddress(name, bytes), new BytecodeURLStreamHandler(bytes));
            } catch (final MalformedURLException exception) {
                throw new EasySystemException(exception.getMessage(), exception);
            }

        }

        return url;

    }

    /**
     * The address of a compiled class. It contains a hash of the bytes, because the Groovy compiler remembers what it
     * read from an address, for all class loaders and as long as there is enough memory. With the same address for each
     * version of a class, an extension could not call a new method of another extension that was updated.
     */
    private static String toAddress(final String resourceName, final byte[] byteCode) {
        return "file:/GroovyLoaderClassPath/" + UUID.nameUUIDFromBytes(byteCode) + "/" + resourceName;
    }

    private String toResourceName(final String className) {
        return className.replace('.', '/') + ".class";
    }

}

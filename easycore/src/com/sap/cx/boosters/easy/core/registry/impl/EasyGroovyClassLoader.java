package com.sap.cx.boosters.easy.core.registry.impl;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import groovy.lang.GroovyClassLoader;
import org.codehaus.groovy.control.BytecodeProcessor;
import org.codehaus.groovy.control.CompilerConfiguration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.HashMap;
import java.util.Map;

// https://stackoverflow.com/questions/38866473/can-a-class-declared-in-groovy-script-be-accessed-in-javassist

public class EasyGroovyClassLoader extends GroovyClassLoader {

    private Map<String,byte[]> byteCodeStore = new HashMap<>();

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

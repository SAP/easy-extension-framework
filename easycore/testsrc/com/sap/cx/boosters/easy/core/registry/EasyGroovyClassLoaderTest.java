package com.sap.cx.boosters.easy.core.registry;

import com.sap.cx.boosters.easy.core.registry.impl.EasyGroovyClassLoader;
import de.hybris.bootstrap.annotations.UnitTest;
import groovy.lang.Script;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@UnitTest
@DisplayName("EasyGroovyClassLoader Tests")
class EasyGroovyClassLoaderTest {

    private static final String SOURCES = "src/main/groovy";
    private static final String MODELS = "gensrc/main/groovy";

    @TempDir
    private Path repository;

    private EasyGroovyClassLoader classLoader;

    @BeforeEach
    void setUp() {
        classLoader = new EasyGroovyClassLoader(this.getClass().getClassLoader(), new CompilerConfiguration());
    }

    @AfterEach
    void tearDown() throws IOException {
        classLoader.close();
    }

    @ParameterizedTest(name = "{0} → {1} → {2}")
    @CsvSource({"flip,flip,flip", "flip,flop,flip", "flop,flip,flip"})
    @DisplayName("Each installation uses its own version of the script and of its classes")
    void newVersionIsUsed(final String first, final String second, final String third) throws Exception {
        int version = 0;
        for (final String slot : new String[]{first, second, third}) {
            version++;
            write(slot, "demo", "demo/Helper.groovy", "package demo\nclass Helper { static String version() { ({ 'v" + version + "' })() } }");
            write(slot, "demo", "EasyBeans.groovy", "demo.Helper.version() + ' script" + version + "'");

            classLoader.removeClasspathsForExtension("demo");

            assertEquals("v" + version + " script" + version, runBeans(slot, "demo"));
        }
    }

    @Test
    @DisplayName("A class that was loaded from the old version after its removal is not kept either")
    void classLoadedAfterRemoval() throws Exception {
        write("flip", "demo", "demo/Helper.groovy", "package demo\nclass Helper { static String version() { 'old' } }");
        write("flip", "demo", "EasyBeans.groovy", "'nothing'");
        runBeans("flip", "demo");
        classLoader.removeClasspathsForExtension("demo");
        classLoader.loadClass("demo.Helper");

        write("flip", "demo", "demo/Helper.groovy", "package demo\nclass Helper { static String version() { 'new' } }");
        write("flip", "demo", "EasyBeans.groovy", "demo.Helper.version()");
        classLoader.removeClasspathsForExtension("demo");

        assertEquals("new", runBeans("flip", "demo"));
    }

    @ParameterizedTest(name = "other extension loaded first: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("The classes of other extensions are kept")
    void otherExtensionsKeepTheirClasses(final boolean loadedFirst) throws Exception {
        write("flip", "base", "base/Shared.groovy", "package base\nclass Shared { }");
        write("flip", "base", "EasyBeans.groovy", loadedFirst ? "base.Shared" : "'nothing'");
        write("flip", "demo", "EasyBeans.groovy", "base.Shared");
        runBeans("flip", "base");
        final Object shared = runBeans("flip", "demo");

        classLoader.removeClasspathsForExtension("demo");

        assertSame(shared, runBeans("flip", "demo"));
        assertSame(shared, classLoader.loadClass("base.Shared"));

        classLoader.removeClasspathsForExtension("base");
        classLoader.addClasspath(directory("flip", "base", SOURCES).toString());

        assertNotSame(shared, classLoader.loadClass("base.Shared"));
    }

    @Test
    @DisplayName("Beans use the same model classes that were loaded before them in the same installation")
    void modelsAndBeansShareClasses() throws Exception {
        for (final String slot : new String[]{"flip", "flop"}) {
            final Path models = directory(slot, "demo", MODELS);
            Files.createDirectories(models.resolve("demo"));
            Files.writeString(models.resolve("demo/DemoModel.groovy"), "package demo\nclass DemoModel { String slot = '" + slot + "' }");
            write(slot, "demo", "EasyBeans.groovy", "new demo.DemoModel()");

            classLoader.removeClasspathsForExtension("demo");
            classLoader.addURL(models.toUri().toURL());
            final Class<?> model = classLoader.loadClass("demo.DemoModel");
            final Object bean = runBeans(slot, "demo");

            assertSame(model, bean.getClass());
            assertEquals(slot, model.getMethod("getSlot").invoke(bean));
        }
    }

    @Test
    @DisplayName("If an update fails, the old version still finds classes that it has not used before")
    void oldVersionStaysUsable() throws Exception {
        write("flip", "demo", "demo/Late.groovy", "package demo\nclass Late { }");
        write("flip", "demo", "EasyBeans.groovy", "'nothing'");
        runBeans("flip", "demo");

        classLoader.removeClasspathsForExtension("demo");

        assertNotNull(classLoader.loadClass("demo.Late"));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"flip,flip", "flip,flop"})
    @DisplayName("The compiler sees the new methods of another extension that was updated")
    void compilerSeesTheNewVersionOfAnotherExtension(final String first, final String second) throws Exception {
        final String caller = "@groovy.transform.CompileStatic\nclass Caller { static String call() { base.Shared.%s() } }\nCaller.call()";
        write(first, "base", "base/Shared.groovy", "package base\nclass Shared { static String before() { 'old' } }");
        write(first, "base", "EasyBeans.groovy", "base.Shared");
        write(first, "demo", "EasyBeans.groovy", caller.formatted("before"));
        runBeans(first, "base");
        assertEquals("old", runBeans(first, "demo"));

        write(second, "base", "base/Shared.groovy", "package base\nclass Shared { static String after() { 'new' } }");
        write(second, "base", "EasyBeans.groovy", "base.Shared");
        write(second, "demo", "EasyBeans.groovy", caller.formatted("after"));
        classLoader.removeClasspathsForExtension("base");
        runBeans(second, "base");
        classLoader.removeClasspathsForExtension("demo");

        assertEquals("new", runBeans(second, "demo"));
    }

    @Test
    @DisplayName("The address of a compiled class leads to its bytes, and is another one for another version")
    void addressOfACompiledClass() throws Exception {
        final String name = "Compiled.class";
        classLoader.parseClass("class Compiled { static String before() { 'old' } }", "Compiled.groovy");
        final URL old = classLoader.getResource(name);
        assertTrue(old.getPath().endsWith("/" + name), old.toString());
        try (InputStream stream = old.openStream(); InputStream direct = classLoader.getResourceAsStream(name)) {
            assertArrayEquals(direct.readAllBytes(), stream.readAllBytes());
        }
        assertEquals(old.toString(), classLoader.getResource(name).toString());

        classLoader.parseClass("class Compiled { static String after() { 'new' } }", "Compiled2.groovy");

        assertNotEquals(old.toString(), classLoader.getResource(name).toString());
    }

    @Test
    @DisplayName("Directories with a space in their name are recognised")
    void directoryWithSpace() throws Exception {
        final Path old = Files.createDirectories(repository.resolve("my shop/flip/demo"));
        final Path next = Files.createDirectories(repository.resolve("my shop/flop/demo"));
        Files.writeString(old.resolve("Helper.groovy"), "class Helper { static String version() { 'old' } }");
        Files.writeString(next.resolve("Helper.groovy"), "class Helper { static String version() { 'new' } }");
        classLoader.addURL(old.toUri().toURL());
        assertEquals("old", classLoader.loadClass("Helper").getMethod("version").invoke(null));

        classLoader.removeClasspathsForExtension("demo");
        classLoader.addURL(next.toUri().toURL());

        assertEquals("new", classLoader.loadClass("Helper").getMethod("version").invoke(null));
    }

    private Path directory(final String slot, final String extension, final String sources) {
        return repository.resolve(slot).resolve(extension).resolve(sources);
    }

    private void write(final String slot, final String extension, final String file, final String content) throws IOException {
        final Path path = directory(slot, extension, SOURCES).resolve(file);
        Files.createDirectories(path.getParent());
        Files.writeString(path, content);
    }

    /** The same steps as in EasyExtensionLoadBeansTaskProcessor */
    private Object runBeans(final String slot, final String extension) throws Exception {
        final Path directory = directory(slot, extension, SOURCES);
        classLoader.addClasspath(directory.toString());
        final Class<?> script = classLoader.parseClass(directory.resolve("EasyBeans.groovy").toFile());
        return ((Script) script.getDeclaredConstructor().newInstance()).run();
    }

}

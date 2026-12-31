/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link EasyBackofficeBeans}.
 */
@UnitTest
@DisplayName("EasyBackofficeBeans Unit Tests")
class EasyBackofficeBeansTest {

    @TempDir
    Path directory;

    private final EasyBackofficeBeans beans = new EasyBackofficeBeans();

    private final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();

    private BackofficeComponentsBundle bundle(final String script) throws IOException {
        Files.writeString(directory.resolve("Greeter.groovy"), "class Greeter { String text\n void check() { assert text }\n String greet() { text } }");
        Files.writeString(directory.resolve("EasyBackofficeBeans.groovy"), script);
        final BackofficeComponentsBundle bundle = new BackofficeComponentsBundle(new BackofficeComponentsSource("first", directory.resolve("none"), directory, directory.resolve("none")),
                getClass().getClassLoader(), getClass().getClassLoader());
        bundle.setBeanDefinitions(beans.read(bundle));
        return bundle;
    }

    @Test
    @DisplayName("an update replaces the beans, and an uninstallation removes them")
    void replacesBeans() throws Exception {
        final BackofficeComponentsBundle first = bundle("easyBackofficeBeans { greeter(Greeter) { text = 'first' }\n old(Greeter) }");
        beans.replace(beanFactory, null, first);
        assertEquals("first", greet());

        final BackofficeComponentsBundle second = bundle("easyBackofficeBeans { greeter(Greeter) { text = 'second' } }");
        beans.checkNames(beanFactory, first, second);
        beans.replace(beanFactory, first, second);
        assertEquals("second", greet());
        assertFalse(beanFactory.containsBean("old"));

        beans.replace(beanFactory, second, null);
        assertEquals(0, beanFactory.getBeanDefinitionCount());
    }

    @Test
    @DisplayName("the last version comes back if a new bean can't be created")
    void failedUpdate() throws Exception {
        final BackofficeComponentsBundle first = bundle("easyBackofficeBeans { greeter(Greeter) { text = 'first' } }");
        beans.replace(beanFactory, null, first);
        final BackofficeComponentsBundle broken = bundle("easyBackofficeBeans { other(Greeter) { text = 'other' }\n greeter(Greeter) { it.initMethod = 'check' } }");

        final String message = assertThrows(BackofficeComponentsException.class, () -> beans.replace(beanFactory, first, broken)).getMessage();

        assertTrue(message.contains("greeter"), message);
        assertEquals("first", greet());
        assertFalse(beanFactory.containsBean("other"));
    }

    @Test
    @DisplayName("a bean of the Backoffice can't be replaced")
    void existingName() throws IOException {
        beanFactory.registerSingleton("greeter", "a bean of the Backoffice");
        final BackofficeComponentsBundle bundle = bundle("easyBackofficeBeans { greeter(Greeter) }");

        final String message = assertThrows(BackofficeComponentsException.class, () -> beans.checkNames(beanFactory, null, bundle)).getMessage();

        assertTrue(message.contains("greeter") && message.contains("exists already"), message);
    }

    @Test
    @DisplayName("an error in the script names the file, and nothing is registered")
    void errorInScript() {
        final String message = assertThrows(BackofficeComponentsException.class, () -> bundle("easyBackofficeBeans { throw new IllegalStateException('oh') }")).getMessage();
        assertTrue(message.contains("EasyBackofficeBeans.groovy") && message.contains("oh"), message);
    }

    private String greet() throws ReflectiveOperationException {
        final Object greeter = beanFactory.getBean("greeter");
        return (String) greeter.getClass().getMethod("greet").invoke(greeter);
    }

}

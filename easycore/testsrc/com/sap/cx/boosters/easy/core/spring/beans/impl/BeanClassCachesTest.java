/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import de.hybris.bootstrap.annotations.UnitTest;
import groovy.lang.GroovyClassLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.InitDestroyAnnotationBeanPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.CommonAnnotationBeanPostProcessor;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the clean-up of Spring's caches, with real application contexts.
 */
@UnitTest
@DisplayName("BeanClassCaches Tests")
class BeanClassCachesTest {

    private GenericApplicationContext core;
    private GenericApplicationContext web;
    private BeanClassCaches caches;
    private final GroovyClassLoader easyClassLoader = new GroovyClassLoader();
    private final EasyClassesRegistry easyClassesRegistry = mock(EasyClassesRegistry.class);

    public static class JavaBean {
    }

    @BeforeEach
    void setUp() {
        core = newContext();
        web = newContext();
        caches = new BeanClassCaches() {
            @Override
            protected Collection<ApplicationContext> getContexts() {
                return List.of(core, web);
            }
        };
        caches.setEasyClassesRegistry(easyClassesRegistry);
        when(easyClassesRegistry.getGroovyClassLoader()).thenReturn(easyClassLoader);
    }

    @AfterEach
    void tearDown() throws IOException {
        easyClassLoader.close();
        core.close();
        web.close();
    }

    @Test
    @DisplayName("After an installation, Spring forgets the classes of easy extensions in each context, and keeps the others")
    void classesAreForgottenAfterLoading() {
        for (final GenericApplicationContext context : List.of(core, web)) {
            final Class<?> easyClass = newEasyClass();
            context.registerBean("easyBean", easyClass);
            context.registerBean("javaBean", JavaBean.class);
            context.getBean("easyBean");
            context.getBean("javaBean");
            assertTrue(cacheOf(context).containsKey(easyClass), "Spring does not remember classes there any more, so this clean-up is not needed");
        }

        caches.finishLoading("demo", true);

        for (final GenericApplicationContext context : List.of(core, web)) {
            assertTrue(cacheOf(context).keySet().stream().noneMatch(type -> type.getClassLoader() instanceof GroovyClassLoader));
            assertTrue(cacheOf(context).containsKey(JavaBean.class));
        }
    }

    @Test
    @DisplayName("They are also forgotten when the extension is uninstalled, and the bean can be created again")
    void classesAreForgottenAfterUninstallation() {
        final Class<?> easyClass = newEasyClass();
        core.registerBean("easyBean", easyClass);
        core.getBean("easyBean");

        caches.unload("demo");

        assertFalse(cacheOf(core).containsKey(easyClass));
        core.getDefaultListableBeanFactory().destroySingleton("easyBean");
        assertSame(easyClass, core.getBean("easyBean").getClass());
    }

    @Test
    @DisplayName("An old class can be unloaded after the next version was installed")
    void oldClassCanBeUnloaded() throws Exception {
        final Reference<Class<?>> old = this.installOldVersion();
        easyClassLoader.clearCache();
        core.getDefaultListableBeanFactory().removeBeanDefinition("easyBean");
        core.registerBean("easyBean", newEasyClass());
        core.getBean("easyBean");

        caches.finishLoading("demo", true);

        for (int i = 0; i < 20 && !old.refersTo(null); i++) {
            System.gc();
            Thread.sleep(50);
        }
        assertTrue(old.refersTo(null), "Something still holds the old class");
    }

    private Reference<Class<?>> installOldVersion() {
        final Class<?> easyClass = newEasyClass();
        core.registerBean("easyBean", easyClass, definition -> definition.getPropertyValues().add("text", "old"));
        core.getBean("easyBean");
        return new WeakReference<>(easyClass);
    }

    @Test
    @DisplayName("A closed context does not stop an installation")
    void closedContext() {
        web.close();

        assertDoesNotThrow(() -> caches.finishLoading("demo", true));
    }

    private static GenericApplicationContext newContext() {
        final GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(CommonAnnotationBeanPostProcessor.class);
        context.refresh();
        return context;
    }

    private Class<?> newEasyClass() {
        return easyClassLoader.parseClass("class EasyBean { String text }");
    }

    @SuppressWarnings("unchecked")
    private static Map<Class<?>, ?> cacheOf(final GenericApplicationContext context) {
        final InitDestroyAnnotationBeanPostProcessor processor = context.getBean(CommonAnnotationBeanPostProcessor.class);
        return (Map<Class<?>, ?>) ReflectionTestUtils.getField(processor, InitDestroyAnnotationBeanPostProcessor.class, "lifecycleMetadataCache");
    }

}

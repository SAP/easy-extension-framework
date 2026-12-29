/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.ListFactoryBean;
import org.springframework.beans.factory.config.MapFactoryBean;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.ManagedList;
import org.springframework.beans.factory.support.ManagedMap;
import org.springframework.context.support.GenericApplicationContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for beans that are added to lists and maps of other beans, with real application contexts.
 */
@UnitTest
@DisplayName("BeanContributions Tests")
class BeanContributionsTest {

    private static final String A = "extensionA";
    private static final String B = "extensionB";

    private GenericApplicationContext core;
    private GenericApplicationContext web;
    private DefaultListableBeanFactory beans;
    private DefaultListableBeanFactory webBeans;
    private BeanContributions contributions;

    public static class Hook {
        /** Beans can be equal, but they are not the same */
        @Override
        public boolean equals(final Object other) {
            return other instanceof Hook;
        }

        @Override
        public int hashCode() {
            return 1;
        }
    }

    public static class Strategy {
        private List<Hook> hooks;
        private Map<String, Hook> byName;

        public void setHooks(final List<Hook> hooks) {
            this.hooks = hooks;
        }

        public void setByName(final Map<String, Hook> byName) {
            this.byName = byName;
        }
    }

    /** As the converters of SAP Commerce: the list is in the superclass */
    public static class SpecialStrategy extends Strategy {
    }

    /** As the registry of the command factories: only a setter, and a collection */
    public static class Registry {
        private Collection<Hook> hooks;

        public void setHooks(final Collection<Hook> hooks) {
            this.hooks = hooks;
        }
    }

    public static class Copying {
        private final List<Hook> hooks;

        public Copying(final List<Hook> hooks) {
            this.hooks = new ArrayList<>(hooks);
        }
    }

    @BeforeEach
    void setUp() {
        core = new GenericApplicationContext();
        beans = core.getDefaultListableBeanFactory();
        web = new GenericApplicationContext(core);
        webBeans = web.getDefaultListableBeanFactory();
        contributions = new BeanContributions(() -> List.of(webBeans), () -> true);
        for (final String name : List.of("first", "last", "mine")) {
            beans.registerBeanDefinition(name, define(Hook.class).getBeanDefinition());
        }
        beans.registerBeanDefinition("hooks", define(ListFactoryBean.class).addPropertyValue("sourceList", list()).getBeanDefinition());
        beans.registerAlias("hooks", "hooksAlias");
        beans.registerBeanDefinition("shared", define(Strategy.class).addPropertyReference("hooks", "hooks").getBeanDefinition());
        beans.registerBeanDefinition("own", define(SpecialStrategy.class).addPropertyValue("hooks", list()).getBeanDefinition());
        webBeans.registerBeanDefinition("webStrategy", define(Strategy.class).addPropertyReference("hooks", "hooksAlias").getBeanDefinition());
    }

    @AfterEach
    void tearDown() {
        web.close();
        core.close();
    }

    private static BeanDefinitionBuilder define(final Class<?> type) {
        return BeanDefinitionBuilder.genericBeanDefinition(type);
    }

    private static ManagedList<Object> list() {
        final ManagedList<Object> list = new ManagedList<>();
        list.add(new RuntimeBeanReference("first"));
        list.add(new RuntimeBeanReference("last"));
        return list;
    }

    private void start() {
        core.refresh();
        web.refresh();
    }

    private Hook hook(final String name) {
        return beans.getBean(name, Hook.class);
    }

    private static List<Hook> hooks(final GenericApplicationContext context, final String name) {
        return context.getBean(name, Strategy.class).hooks;
    }

    /** By identity */
    private void assertHooks(final Collection<Hook> actual, final String... names) {
        assertEquals(names.length, actual.size());
        int index = 0;
        for (final Hook hook : actual) {
            assertSame(hook(names[index]), hook, names[index]);
            index++;
        }
    }

    @Test
    @DisplayName("adds to a list that is a bean, for all beans that share it, once after three reloads, and removes it")
    void listBean() {
        start();
        for (int round = 0; round < 4; round++) {
            beans.registerBeanDefinition("mine", define(Hook.class).getBeanDefinition());
            contributions.startLoading(A);
            contributions.addToList(beans, "hooks", "mine", null, null, A);
            // The closure runs again for the web context
            contributions.addToList(webBeans, "hooks", "mine", null, null, A);
            contributions.finishLoading(A, true);

            assertHooks(hooks(core, "shared"), "first", "last", "mine");
            assertHooks(hooks(web, "webStrategy"), "first", "last", "mine");
        }
        beans.registerBeanDefinition("later", define(Strategy.class).addPropertyReference("hooks", "hooks").getBeanDefinition());
        assertHooks(hooks(core, "later"), "first", "last", "mine");

        contributions.unload(A);

        assertHooks(hooks(core, "shared"), "first", "last");
        assertHooks(hooks(web, "webStrategy"), "first", "last");
        assertHooks(hooks(core, "later"), "first", "last");
    }

    @Test
    @DisplayName("somebody who goes through the list is not disturbed")
    void whileInUse() {
        start();
        for (final String target : List.of("hooks", "own.hooks")) {
            final Strategy strategy = core.getBean(target.equals("hooks") ? "shared" : "own", Strategy.class);
            int count = 0;
            for (final Hook ignored : strategy.hooks) {
                if (count++ == 0) {
                    contributions.addToList(beans, target, "mine", null, null, A);
                }
            }
            assertEquals(2, count);
            for (final Hook ignored : strategy.hooks) {
                contributions.unload(A);
            }
            assertHooks(strategy.hooks, "first", "last");
        }
    }

    @Test
    @DisplayName("adds to a list in a property, before or after another bean")
    void property() {
        start();
        contributions.addToList(beans, "own.hooks", "mine", "last", null, A);
        assertHooks(hooks(core, "own"), "first", "mine", "last");
        assertHooks(hooks(core, "shared"), "first", "last");

        contributions.addToList(beans, "own.hooks", "mine", null, "last", A);
        assertHooks(hooks(core, "own"), "first", "last", "mine");

        contributions.addToList(beans, "own.hooks", "mine", "first", null, A);
        assertHooks(hooks(core, "own"), "mine", "first", "last");

        contributions.unload(A);
        assertHooks(hooks(core, "own"), "first", "last");
    }

    @Test
    @DisplayName("adds to a collection, and to a property without a value")
    void collectionAndEmptyProperty() {
        beans.registerBeanDefinition("registry", define(Registry.class).addPropertyValue("hooks", list()).getBeanDefinition());
        beans.registerBeanDefinition("empty", define(Strategy.class).getBeanDefinition());
        start();

        contributions.addToList(beans, "registry.hooks", "mine", null, null, A);
        contributions.addToList(beans, "empty.hooks", "mine", null, null, A);
        contributions.addToMap(beans, "empty.byName", "key", "mine", A);

        assertHooks(beans.getBean(Registry.class).hooks, "first", "last", "mine");
        assertHooks(hooks(core, "empty"), "mine");
        assertSame(hook("mine"), beans.getBean("empty", Strategy.class).byName.get("key"));
    }

    @Test
    @DisplayName("adds to a map, does not overwrite the value of another one")
    void map() {
        final ManagedMap<Object, Object> values = new ManagedMap<>();
        values.put("a", new RuntimeBeanReference("first"));
        beans.registerBeanDefinition("map", define(MapFactoryBean.class).addPropertyValue("sourceMap", values).getBeanDefinition());
        beans.registerBeanDefinition("strategy", define(Strategy.class).addPropertyReference("byName", "map").getBeanDefinition());
        start();
        final Strategy strategy = beans.getBean("strategy", Strategy.class);

        for (int round = 0; round < 2; round++) {
            beans.registerBeanDefinition("mine", define(Hook.class).getBeanDefinition());
            contributions.addToMap(beans, "map", "b", "mine", A);
            assertSame(hook("mine"), strategy.byName.get("b"));
            assertEquals(List.of("a", "b"), List.copyOf(strategy.byName.keySet()));
        }
        assertThrows(EasyExtensionTaskProcessingException.class, () -> contributions.addToMap(beans, "map", "a", "mine", A));
        assertSame(hook("first"), strategy.byName.get("a"));

        contributions.unload(A);
        assertEquals(new HashMap<>(Map.of("a", hook("first"))), strategy.byName);
    }

    @Test
    @DisplayName("two extensions, only the bean of the uninstalled one is removed, also if both are equal")
    void twoExtensions() {
        beans.registerBeanDefinition("other", define(Hook.class).getBeanDefinition());
        start();
        contributions.addToList(beans, "hooks", "mine", null, null, A);
        contributions.addToList(beans, "hooks", "other", null, null, B);

        contributions.unload(A);
        assertHooks(hooks(core, "shared"), "first", "last", "other");
        contributions.unload(B);
        assertHooks(hooks(core, "shared"), "first", "last");
    }

    @Test
    @DisplayName("a new version that does not add the bean any more removes it, a failed one keeps it")
    void loading() {
        start();
        contributions.startLoading(A);
        contributions.addToList(beans, "hooks", "mine", null, null, A);
        contributions.finishLoading(A, false);
        assertHooks(hooks(core, "shared"), "first", "last");

        contributions.addToList(beans, "hooks", "mine", null, null, A);
        contributions.startLoading(A);
        contributions.finishLoading(A, false);
        assertHooks(hooks(core, "shared"), "first", "last", "mine");

        contributions.startLoading(A);
        contributions.finishLoading(A, true);
        assertHooks(hooks(core, "shared"), "first", "last");
    }

    @Test
    @DisplayName("fails with a clear message, and changes nothing")
    void mistakes() {
        beans.registerBeanDefinition("copying", define(Copying.class).addConstructorArgReference("hooks").getBeanDefinition());
        start();
        for (final String target : List.of("missing", "missing.hooks", "own.missing", "own", "hooks")) {
            final var exception = assertThrows(EasyExtensionTaskProcessingException.class, () -> contributions.addToList(beans, target, "mine", null, null, A), target);
            assertTrue(exception.getMessage().contains(target.equals("hooks") ? "copying" : target.replace("missing.hooks", "missing").replace("own.missing", "missing")), exception.getMessage());
        }
        assertThrows(EasyExtensionTaskProcessingException.class, () -> contributions.addToList(beans, "own.hooks", "mine", "mine", null, A));
        assertHooks(hooks(core, "own"), "first", "last");
        assertHooks(hooks(core, "shared"), "first", "last");
        assertHooks(beans.getBean(Copying.class).hooks, "first", "last");
    }
}

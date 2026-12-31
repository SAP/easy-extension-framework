/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import groovy.lang.GroovyClassLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.CachedIntrospectionResults;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.groovy.GroovyBeanDefinitionReader;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.ReflectionUtils;

import java.beans.Introspector;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The beans that easy extensions define in <code>src/main/backoffice/EasyBackofficeBeans.groovy</code> for the context of the Backoffice.
 */
public class EasyBackofficeBeans {

    static final String SCRIPT = "EasyBackofficeBeans";

    private static final Logger LOG = LoggerFactory.getLogger(EasyBackofficeBeans.class);

    /**
     * Runs the script of the extension.
     *
     * @return the definitions by their names, empty if there is no script
     */
    Map<String, BeanDefinition> read(final BackofficeComponentsBundle bundle) {
        final BackofficeComponentsClassLoader classLoader = bundle.getClassLoader();
        if (!classLoader.getCompiledClassNames().contains(SCRIPT)) {
            return Map.of();
        }
        try (DefinitionsReader reader = new DefinitionsReader()) {
            if (!(classLoader.loadClass(SCRIPT).getDeclaredConstructor().newInstance() instanceof EasyBackofficeBeansScript script)) {
                throw new BackofficeComponentsException(SCRIPT + ".groovy must be a script with easyBackofficeBeans { … }");
            }
            script.setReader(reader.reader);
            script.run();
            final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();
            for (final String name : reader.beanFactory.getBeanDefinitionNames()) {
                definitions.put(name, reader.beanFactory.getBeanDefinition(name));
            }
            return definitions;
        } catch (final ReflectiveOperationException | RuntimeException exception) {
            throw new BackofficeComponentsException(String.format("%s.groovy of extension '%s' has an error: %s", SCRIPT, bundle.getExtensionId(), exception.getMessage()), exception);
        }
    }

    /** Another bean would be replaced, and an uninstallation couldn't bring it back */
    void checkNames(final DefaultListableBeanFactory beanFactory, final BackofficeComponentsBundle old, final BackofficeComponentsBundle bundle) {
        for (final String name : bundle.getBeanDefinitions().keySet()) {
            final boolean own = old != null && old.getBeanDefinitions().containsKey(name);
            if (!own && beanFactory.containsBean(name)) {
                throw new BackofficeComponentsException(String.format("The bean '%s' of extension '%s' exists already. Give it another name.", name, bundle.getExtensionId()));
            }
        }
    }

    /**
     * Removes the beans of the old version and adds those of the new one. If a new bean can't be created, the old ones come back.
     *
     * @param old    the version to remove, or null
     * @param bundle the version to add, or null
     */
    void replace(final DefaultListableBeanFactory beanFactory, final BackofficeComponentsBundle old, final BackofficeComponentsBundle bundle) {
        this.remove(beanFactory, old);
        try {
            this.add(beanFactory, bundle);
        } catch (final BeansException exception) {
            this.remove(beanFactory, bundle);
            if (old != null) {
                old.getBeanDefinitions().forEach(beanFactory::registerBeanDefinition);
            }
            clearCaches(bundle);
            throw new BackofficeComponentsException(String.format("A bean of extension '%s' can't be created: %s", bundle.getExtensionId(), exception.getMessage()), exception);
        }
        clearCaches(old);
    }

    private void add(final DefaultListableBeanFactory beanFactory, final BackofficeComponentsBundle bundle) {
        if (bundle != null) {
            bundle.getBeanDefinitions().forEach(beanFactory::registerBeanDefinition);
            bundle.getBeanDefinitions().forEach((name, definition) -> {
                if (definition.isSingleton() && !definition.isLazyInit() && !definition.isAbstract()) {
                    beanFactory.getBean(name);
                }
            });
        }
    }

    private void remove(final DefaultListableBeanFactory beanFactory, final BackofficeComponentsBundle bundle) {
        if (bundle != null) {
            for (final String name : bundle.getBeanDefinitions().keySet()) {
                if (beanFactory.containsBeanDefinition(name)) {
                    beanFactory.removeBeanDefinition(name);
                }
            }
        }
    }

    /** Spring and Java remember classes. The old ones could not be unloaded. */
    private static void clearCaches(final BackofficeComponentsBundle bundle) {
        if (bundle != null) {
            final GroovyClassLoader classLoader = bundle.getClassLoader();
            CachedIntrospectionResults.clearClassLoader(classLoader);
            ReflectionUtils.clearCache();
            AnnotationUtils.clearCache();
            ResolvableType.clearCache();
            Introspector.flushCaches();
            LOG.debug("Removed the classes of extension '{}' from the caches", bundle.getExtensionId());
        }
    }

    /** Reads the definitions into a factory of their own, so nothing changes before everything is checked */
    private static final class DefinitionsReader implements AutoCloseable {

        private final DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();

        private final GroovyBeanDefinitionReader reader = new GroovyBeanDefinitionReader(beanFactory);

        @Override
        public void close() {
            beanFactory.destroySingletons();
        }

    }

}

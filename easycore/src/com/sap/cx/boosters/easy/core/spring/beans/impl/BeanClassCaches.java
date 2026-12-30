/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import com.sap.cx.boosters.easy.core.spring.beans.ExtensionBeansHandler;
import com.sap.cx.boosters.easy.core.spring.beans.LoadBeansService;
import de.hybris.platform.core.Registry;
import groovy.lang.GroovyClassLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.ShadowMatchUtils;
import org.springframework.beans.CachedIntrospectionResults;
import org.springframework.beans.factory.annotation.InitDestroyAnnotationBeanPostProcessor;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.support.AbstractBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.ReflectionUtils;

import java.beans.Introspector;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Removes the classes of easy extensions from the caches of Spring and Java that remember classes, some of them forever. Each installation compiles
 * new classes. Without this, the old ones could not be unloaded, and the metaspace would grow with each of them.
 * <p>
 * They are only caches. Spring fills them again for the classes that are still in use.
 */
public class BeanClassCaches implements ExtensionBeansHandler {

    private static final Logger LOG = LoggerFactory.getLogger(BeanClassCaches.class);

    /** Spring has no method to clear it */
    private static final String LIFECYCLE_METADATA_CACHE = "lifecycleMetadataCache";

    private LoadBeansService loadBeansService;

    private EasyClassesRegistry easyClassesRegistry;

    @Override
    public void startLoading(final String extensionId) {
        // The old beans are still in use
    }

    @Override
    public void finishLoading(final String extensionId, final boolean successful) {
        this.clear();
    }

    @Override
    public void unload(final String extensionId) {
        this.clear();
    }

    /** A cache that can't be cleared must not stop an installation */
    private void clear() {
        try {
            ShadowMatchUtils.clearCache();
            // These give their classes back when memory is short. This way, they do not wait for that.
            ReflectionUtils.clearCache();
            AnnotationUtils.clearCache();
            ResolvableType.clearCache();
            CachedIntrospectionResults.clearClassLoader(easyClassesRegistry.getGroovyClassLoader());
            Introspector.flushCaches();
            for (final ApplicationContext context : this.getContexts()) {
                if (context instanceof ConfigurableApplicationContext configurable && configurable.isActive()
                        && configurable.getBeanFactory() instanceof AbstractBeanFactory beanFactory) {
                    beanFactory.getBeanPostProcessors().forEach(BeanClassCaches::clear);
                }
            }
        } catch (final RuntimeException exception) {
            LOG.warn("The caches of Spring keep old classes of easy extensions. The metaspace grows with each installation until a restart.", exception);
        }
    }

    protected Collection<ApplicationContext> getContexts() {
        final List<ApplicationContext> contexts = new ArrayList<>(loadBeansService.getSpringWebContexts().values());
        contexts.add(Registry.getCoreApplicationContext());
        return contexts;
    }

    private static void clear(final BeanPostProcessor processor) {
        if (processor instanceof InitDestroyAnnotationBeanPostProcessor) {
            final Field field = ReflectionUtils.findField(InitDestroyAnnotationBeanPostProcessor.class, LIFECYCLE_METADATA_CACHE);
            if (field == null) {
                throw new IllegalStateException("This version of Spring has no field " + LIFECYCLE_METADATA_CACHE);
            }
            ReflectionUtils.makeAccessible(field);
            if (ReflectionUtils.getField(field, processor) instanceof Map<?, ?> cache) {
                cache.keySet().removeIf(key -> key instanceof Class<?> type && type.getClassLoader() instanceof GroovyClassLoader);
            }
        }
    }

    public void setLoadBeansService(final LoadBeansService loadBeansService) {
        this.loadBeansService = loadBeansService;
    }

    public void setEasyClassesRegistry(final EasyClassesRegistry easyClassesRegistry) {
        this.easyClassesRegistry = easyClassesRegistry;
    }

}

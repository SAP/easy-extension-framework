/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.components.web;

import com.hybris.cockpitng.core.AbstractCockpitComponentDefinition;
import com.hybris.cockpitng.core.CockpitComponentDefinitionService;
import com.hybris.cockpitng.core.persistence.WidgetPersistenceService;
import com.hybris.cockpitng.core.persistence.packaging.SimpleHybrisWidgetResourceLoader;
import com.hybris.cockpitng.core.util.Resettable;
import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsInstaller;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsRegistry;
import com.sap.cx.boosters.easy.easybackoffice.components.BackofficeComponentsSource;
import groovy.lang.GroovyClassLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ConfigurableApplicationContext;
import org.zkoss.util.resource.Labels;

import java.nio.file.Files;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The installed Backoffice components of easy extensions. The services of the Backoffice that this package extends ask it for definitions, files and changes
 * of the widget tree.
 * <p>
 * A new version is built and checked completely before it takes the place of the last one. Readers always see one state, never a mix of two.
 */
public class EasyBackofficeComponents implements BackofficeComponentsInstaller, ApplicationContextAware, DisposableBean {

    private static final Logger LOG = LoggerFactory.getLogger(EasyBackofficeComponents.class);

    /** In the order of the installation. It is never changed, only replaced. */
    private volatile Map<String, BackofficeComponentsBundle> bundles = Map.of();

    /** The version that this thread is checking. For this thread it is already installed. */
    private final ThreadLocal<BackofficeComponentsBundle> candidate = new ThreadLocal<>();

    private ApplicationContext applicationContext;

    private BackofficeComponentsRegistry backofficeComponentsRegistry;

    private EasyClassesRegistry easyClassesRegistry;

    private EasyBackofficeBeans easyBackofficeBeans;

    private List<Resettable> caches = List.of();

    /** Called when the Backoffice knows its own components. It gets those of the easy extensions then. */
    void connect() {
        backofficeComponentsRegistry.connect(this);
    }

    @Override
    public void destroy() {
        backofficeComponentsRegistry.disconnect(this);
    }

    @Override
    public void install(final BackofficeComponentsSource source, final boolean checkWidgetTree) {
        this.withBackofficeClassLoader(() -> {
            final BackofficeComponentsBundle bundle = this.build(source, checkWidgetTree);
            final BackofficeComponentsBundle old = bundles.get(source.extensionId());
            easyBackofficeBeans.replace(getBeanFactory(), old, bundle);
            this.replace(source.extensionId(), bundle);
            LOG.info("Easy extension '{}' has {} Backoffice components, {} beans and {} files with changes of the widget tree", source.extensionId(),
                    bundle.getDefinitions().size(), bundle.getBeanDefinitions().size(), bundle.getWidgetTreeChanges().size());
            return bundle;
        });
    }

    @Override
    public void uninstall(final String extensionId) {
        final BackofficeComponentsBundle old = bundles.get(extensionId);
        if (old != null) {
            this.withBackofficeClassLoader(() -> {
                this.replace(extensionId, null);
                easyBackofficeBeans.replace(getBeanFactory(), old, null);
                return old;
            });
        }
    }

    @Override
    public void installAll(final List<BackofficeComponentsSource> sources) {
        for (final BackofficeComponentsSource source : sources) {
            try {
                this.install(source, false);
            } catch (final RuntimeException | LinkageError exception) {
                LOG.error("The Backoffice components of easy extension '{}' are left out", source.extensionId(), exception);
            }
        }
    }

    private BackofficeComponentsBundle build(final BackofficeComponentsSource source, final boolean checkWidgetTree) {
        final EasyComponentDefinitionService definitionService = getExtendedService(CockpitComponentDefinitionService.class, "moduleComponentDefinitionService", EasyComponentDefinitionService.class);
        final EasyWidgetPersistenceService persistenceService = getExtendedService(WidgetPersistenceService.class, "widgetPersistenceService", EasyWidgetPersistenceService.class);
        final GroovyClassLoader sharedClassLoader = easyClassesRegistry.getGroovyClassLoader();
        if (Files.isDirectory(source.sharedDirectory())) {
            synchronized (sharedClassLoader) {
                // It only has the directory already if the extension also has an EasyBeans.groovy
                sharedClassLoader.addClasspath(source.sharedDirectory().toString());
            }
        }
        final BackofficeComponentsBundle bundle = new BackofficeComponentsBundle(source, applicationContext.getClassLoader(), sharedClassLoader);
        bundle.setBeanDefinitions(easyBackofficeBeans.read(bundle));
        easyBackofficeBeans.checkNames(getBeanFactory(), bundles.get(source.extensionId()), bundle);
        candidate.set(bundle);
        try {
            definitionService.createDefinitions(bundle);
            persistenceService.check(bundle, checkWidgetTree);
        } finally {
            candidate.remove();
        }
        return bundle;
    }

    /** A project can replace each service of the Backoffice. This can't work with a foreign one, but everything else goes on. */
    private <T> T getExtendedService(final Class<?> type, final String name, final Class<T> expected) {
        final Object service = applicationContext.getBean(name, type);
        if (!expected.isInstance(service)) {
            throw new BackofficeComponentsException(String.format("The bean '%s' was replaced by %s. For widgets in easy extensions it must be a %s.",
                    name, service.getClass().getName(), expected.getName()));
        }
        return expected.cast(service);
    }

    private void replace(final String extensionId, final BackofficeComponentsBundle bundle) {
        final Map<String, BackofficeComponentsBundle> next = new LinkedHashMap<>(bundles);
        if (bundle == null) {
            next.remove(extensionId);
        } else {
            next.put(extensionId, bundle);
        }
        bundles = Collections.unmodifiableMap(next);
        this.clearCaches();
    }

    private void clearCaches() {
        caches.forEach(Resettable::reset);
        SimpleHybrisWidgetResourceLoader.clearCssCache();
        Labels.reset();
    }

    /** The Backoffice loads its definitions only in a thread with its own class loader */
    private <T> T withBackofficeClassLoader(final Supplier<T> action) {
        final Thread thread = Thread.currentThread();
        final ClassLoader previous = thread.getContextClassLoader();
        thread.setContextClassLoader(applicationContext.getClassLoader());
        try {
            return action.get();
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    /**
     * @return the installed versions, for the thread of an installation with the new version
     */
    public Collection<BackofficeComponentsBundle> getBundles() {
        final BackofficeComponentsBundle checked = candidate.get();
        if (checked == null) {
            return bundles.values();
        }
        final Map<String, BackofficeComponentsBundle> all = new LinkedHashMap<>(bundles);
        all.put(checked.getExtensionId(), checked);
        return all.values();
    }

    /**
     * @param code the code of a definition
     * @return the version of the extension that has this definition
     */
    public Optional<BackofficeComponentsBundle> findByDefinition(final String code) {
        return code == null ? Optional.empty() : getBundles().stream().filter(bundle -> bundle.getDefinitions().containsKey(code)).findFirst();
    }

    /**
     * @param definition a definition of any component
     * @return the version of the extension that this object belongs to
     */
    public Optional<BackofficeComponentsBundle> findByDefinition(final AbstractCockpitComponentDefinition definition) {
        final String path = definition == null ? null : definition.getResourcePath();
        // A page that was opened before an update still has the old definition. It gets the classes of the new version.
        return path == null || !path.startsWith(BackofficeComponentsBundle.PATH_PREFIX) ? Optional.empty()
                : this.getBundles().stream().filter(bundle -> path.startsWith(bundle.getRootPath())).findFirst().or(() -> this.findByDefinition(definition.getCode()));
    }

    /**
     * @return a number that changes with each change of the components
     */
    public long getGeneration() {
        return backofficeComponentsRegistry.getGeneration();
    }

    private DefaultListableBeanFactory getBeanFactory() {
        return (DefaultListableBeanFactory) ((ConfigurableApplicationContext) applicationContext).getBeanFactory();
    }

    @Override
    public void setApplicationContext(final ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    public void setBackofficeComponentsRegistry(final BackofficeComponentsRegistry backofficeComponentsRegistry) {
        this.backofficeComponentsRegistry = backofficeComponentsRegistry;
    }

    public void setEasyClassesRegistry(final EasyClassesRegistry easyClassesRegistry) {
        this.easyClassesRegistry = easyClassesRegistry;
    }

    public void setEasyBackofficeBeans(final EasyBackofficeBeans easyBackofficeBeans) {
        this.easyBackofficeBeans = easyBackofficeBeans;
    }

    public void setCaches(final List<Resettable> caches) {
        this.caches = caches;
    }

}

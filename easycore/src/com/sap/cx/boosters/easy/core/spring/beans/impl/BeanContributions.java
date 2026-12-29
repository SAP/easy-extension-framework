/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.spring.beans.ExtensionBeansHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Adds beans of easy extensions to lists and maps of other beans, and removes them again.
 * <p>
 * Other threads can read these lists and maps at any time. So a list is never changed while somebody can go through it.
 */
class BeanContributions implements ExtensionBeansHandler {

    private static final Logger LOG = LoggerFactory.getLogger(BeanContributions.class);

    private final Map<Key, Contribution> contributions = new LinkedHashMap<>();

    /** For each extension that is being loaded, what it has added until now */
    private final Map<String, Loading> loadings = new HashMap<>();

    private final Supplier<Collection<DefaultListableBeanFactory>> webBeanFactories;

    private final BooleanSupplier failIfUnsupported;

    /**
     * @param webBeanFactories  the beans of all web contexts, these can use lists of the core context
     * @param failIfUnsupported <code>true</code> if nothing must be added when some beans would not notice it
     */
    BeanContributions(final Supplier<Collection<DefaultListableBeanFactory>> webBeanFactories, final BooleanSupplier failIfUnsupported) {
        this.webBeanFactories = webBeanFactories;
        this.failIfUnsupported = failIfUnsupported;
    }

    /**
     * Adds a bean to a list. If the extension has already added it, then the new bean takes the place of the old one.
     *
     * @param target the name of a bean that is a list, or <code>beanName.property</code>
     * @param before the bean is added before this one, or <code>null</code>
     * @param after  the bean is added after this one, or <code>null</code>
     */
    synchronized void addToList(final DefaultListableBeanFactory beanFactory, final String target, final String beanName,
                                final String before, final String after, final String extensionId) {
        if (before != null && after != null) {
            throw new EasyExtensionTaskProcessingException(String.format("Bean '%s' can only be added to '%s' before or after another one, not both.", beanName, target));
        }
        this.add(beanFactory, target, beanName, null, extensionId, (container, bean, old) -> {
            if (!(container instanceof List<?>)) {
                throw new EasyExtensionTaskProcessingException(String.format("'%s' is not a list.", target));
            }
            @SuppressWarnings("unchecked") final List<Object> list = (List<Object>) container;
            final int oldIndex = old == null ? -1 : indexOf(list, old);
            if (before == null && after == null) {
                if (oldIndex >= 0) {
                    list.set(oldIndex, bean);
                } else {
                    list.add(bean);
                }
                return;
            }
            final String neighbour = Objects.requireNonNullElse(before, after);
            if (indexOf(list, beanFactory.getBean(neighbour)) < 0) {
                throw new EasyExtensionTaskProcessingException(String.format("Bean '%s' can't be added next to '%s', which is not in '%s'.", beanName, neighbour, target));
            }
            if (oldIndex >= 0) {
                list.remove(oldIndex);
            }
            list.add(indexOf(list, beanFactory.getBean(neighbour)) + (before == null ? 1 : 0), bean);
        });
    }

    /**
     * Adds a bean to a map. If the extension has already added it, then the new bean takes the place of the old one.
     *
     * @param target the name of a bean that is a map, or <code>beanName.property</code>
     */
    synchronized void addToMap(final DefaultListableBeanFactory beanFactory, final String target, final Object key, final String beanName, final String extensionId) {
        this.add(beanFactory, target, beanName, Objects.requireNonNull(key, "key"), extensionId, (container, bean, old) -> {
            if (!(container instanceof Map<?, ?>)) {
                throw new EasyExtensionTaskProcessingException(String.format("'%s' is not a map.", target));
            }
            @SuppressWarnings("unchecked") final Map<Object, Object> map = (Map<Object, Object>) container;
            final Object present = map.get(key);
            if (present != null && present != old) {
                throw new EasyExtensionTaskProcessingException(String.format("'%s' already has a value for the key '%s'. To replace that bean, use registerAlias.", target, key));
            }
            map.put(key, bean);
        });
    }

    private void add(final DefaultListableBeanFactory beanFactory, final String target, final String beanName, final Object mapKey,
                     final String extensionId, final Change change) {
        this.forgetClosedContexts();
        final String id = Objects.requireNonNullElse(extensionId, "");
        final Target resolved = this.resolve(beanFactory, target, mapKey != null);
        final Key key = new Key(resolved.getOwner(), target, beanName, mapKey, id);
        final Loading loading = loadings.get(id);
        if (loading != null && loading.used.contains(key)) {
            // easyCoreBeans runs again for each web context, but the list of the core context is the same
            return;
        }
        final Contribution old = contributions.get(key);
        final Object bean = beanFactory.getBean(beanName);
        resolved.change(container -> change.apply(container, bean, old == null ? null : old.bean()));
        contributions.put(key, new Contribution(resolved, bean));
        if (loading != null) {
            loading.used.add(key);
            if (old == null) {
                loading.added.add(key);
            }
        }
    }

    @Override
    public synchronized void startLoading(final String extensionId) {
        loadings.put(extensionId, new Loading(new HashSet<>(), new HashSet<>()));
    }

    @Override
    public synchronized void finishLoading(final String extensionId, final boolean successful) {
        final Loading loading = loadings.remove(extensionId);
        if (loading != null) {
            this.removeAll(extensionId, key -> successful ? !loading.used.contains(key) : loading.added.contains(key));
        }
    }

    @Override
    public synchronized void unload(final String extensionId) {
        this.removeAll(extensionId, key -> true);
    }

    private void removeAll(final String extensionId, final Predicate<Key> condition) {
        this.forgetClosedContexts();
        final List<Key> keys = contributions.keySet().stream().filter(key -> key.extensionId().equals(extensionId) && condition.test(key)).toList();
        for (final Key key : keys.reversed()) {
            final Contribution contribution = contributions.remove(key);
            try {
                contribution.target().change(container -> remove(container, key.mapKey(), contribution.bean()));
                LOG.info("Bean '{}' of extension '{}' was removed from '{}'.", key.beanName(), extensionId, key.target());
            } catch (final RuntimeException exception) {
                // The others must still be removed
                LOG.error("Bean '{}' of extension '{}' could not be removed from '{}'.", key.beanName(), extensionId, key.target(), exception);
            }
        }
    }

    private static void remove(final Object container, final Object mapKey, final Object bean) {
        if (container instanceof Map<?, ?> map) {
            if (map.get(mapKey) == bean) {
                map.remove(mapKey);
            }
        } else if (container instanceof List<?> list) {
            final int index = indexOf(list, bean);
            if (index >= 0) {
                list.remove(index);
            }
        }
    }

    /** By identity, because beans can be equal */
    private static int indexOf(final List<?> list, final Object bean) {
        for (int index = 0; index < list.size(); index++) {
            if (list.get(index) == bean) {
                return index;
            }
        }
        return -1;
    }

    private void forgetClosedContexts() {
        contributions.keySet().removeIf(key -> key.owner().getSingletonCount() == 0);
    }

    private Target resolve(final DefaultListableBeanFactory beanFactory, final String target, final boolean map) {
        if (beanFactory.containsBean(target)) {
            return new BeanTarget(getOwner(beanFactory, target), target);
        }
        final int dot = target.lastIndexOf('.');
        final String beanName = dot > 0 ? target.substring(0, dot) : target;
        if (dot < 1 || !beanFactory.containsBean(beanName)) {
            throw new EasyExtensionTaskProcessingException(String.format("There is no bean '%s'.", beanName));
        }
        if (!beanFactory.isSingleton(beanName)) {
            throw new EasyExtensionTaskProcessingException(String.format("Nothing can be added to '%s', because the bean is not a singleton.", target));
        }
        return new PropertyTarget(getOwner(beanFactory, beanName), beanName, target.substring(dot + 1), map);
    }

    /** The context that the bean belongs to, which can be a parent */
    private static DefaultListableBeanFactory getOwner(final DefaultListableBeanFactory beanFactory, final String beanName) {
        DefaultListableBeanFactory owner = beanFactory;
        while (!owner.containsLocalBean(beanName)) {
            final BeanFactory parent = owner.getParentBeanFactory();
            final BeanFactory factory = parent instanceof ConfigurableApplicationContext context ? context.getBeanFactory() : parent;
            if (!(factory instanceof DefaultListableBeanFactory listable)) {
                return owner;
            }
            owner = listable;
        }
        return owner;
    }

    /** Changes a list or a map */
    private interface Change {

        /**
         * @param old what the extension has added before, or <code>null</code>
         */
        void apply(Object container, Object bean, Object old);
    }

    private interface Target {

        DefaultListableBeanFactory getOwner();

        void change(Consumer<Object> change);
    }

    /** A property of a bean gets a new list each time */
    private record PropertyTarget(DefaultListableBeanFactory owner, String beanName, String property, boolean map) implements Target {

        @Override
        public DefaultListableBeanFactory getOwner() {
            return owner;
        }

        @Override
        public void change(final Consumer<Object> change) {
            final Object bean = BeanReferences.unwrap(owner.getBean(beanName));
            final Field field = BeanReferences.getFields(bean).stream().filter(candidate -> candidate.getName().equals(property)).findFirst()
                    .orElseThrow(() -> new EasyExtensionTaskProcessingException(String.format("Bean '%s' has no field '%s'.", beanName, property)));
            final Object old = ReflectionUtils.getField(field, bean);
            final Object changed = switch (old) {
                case null -> map ? new LinkedHashMap<>() : new ArrayList<>();
                case Map<?, ?> values -> new LinkedHashMap<Object, Object>(values);
                case Collection<?> values -> new ArrayList<Object>(values);
                default -> throw new EasyExtensionTaskProcessingException(String.format("'%s.%s' is neither a list nor a map.", beanName, property));
            };
            change.accept(changed);
            final Object value = old instanceof Set ? new LinkedHashSet<>((Collection<?>) changed) : changed;
            if (!field.getType().isInstance(value)) {
                throw new EasyExtensionTaskProcessingException(String.format("Nothing can be added to '%s.%s', which must be a %s.", beanName, property, field.getType().getName()));
            }
            final Method setter = BeanReferences.findSetter(bean, property, value);
            if (setter != null) {
                ReflectionUtils.invokeMethod(setter, bean, value);
            } else {
                ReflectionUtils.setField(field, bean, value);
            }
        }
    }

    /**
     * A list that is a bean itself. All beans share it, so the first change puts a list in its place that can be
     * changed while others go through it.
     */
    private final class BeanTarget implements Target {

        private final DefaultListableBeanFactory owner;
        private final String beanName;

        private BeanTarget(final DefaultListableBeanFactory owner, final String beanName) {
            this.owner = owner;
            this.beanName = beanName;
        }

        @Override
        public DefaultListableBeanFactory getOwner() {
            return owner;
        }

        @Override
        public void change(final Consumer<Object> change) {
            final Object container = owner.getBean(beanName);
            if (container instanceof CopyOnWriteArrayList || container instanceof CopyOnWriteMap) {
                change.accept(container);
                return;
            }
            final Object replacement = switch (container) {
                case List<?> list -> new CopyOnWriteArrayList<Object>(list);
                case Map<?, ?> map -> new CopyOnWriteMap(map);
                default -> throw new EasyExtensionTaskProcessingException(
                        String.format("Bean '%s' is neither a list nor a map. For a property of a bean, use '<bean>.<property>'.", beanName));
            };
            change.accept(replacement);
            this.replace(container, replacement);
        }

        private void replace(final Object container, final Object replacement) {
            final Set<String> names = new LinkedHashSet<>(Arrays.asList(owner.getAliases(beanName)));
            names.add(beanName);
            names.add(owner.canonicalName(beanName));

            final Set<DefaultListableBeanFactory> beanFactories = new LinkedHashSet<>(List.of(owner));
            webBeanFactories.get().stream().filter(factory -> BeanContributions.getOwner(factory, beanName) == owner).forEach(beanFactories::add);
            final List<BeanReferences> references = beanFactories.stream()
                    .map(factory -> new BeanReferences(factory, names, value -> value == container, true).find(Set.of())).toList();
            final Set<String> keeping = new LinkedHashSet<>();
            references.forEach(reference -> {
                keeping.addAll(reference.getUnsupported());
                keeping.addAll(reference.notAccepting(replacement));
            });
            if (!keeping.isEmpty()) {
                final String message = String.format("These beans would not notice that '%s' has changed: %s.", beanName, String.join(", ", keeping));
                if (failIfUnsupported.getAsBoolean()) {
                    throw new EasyExtensionTaskProcessingException(message + " Nothing was added. To add it for the other beans, set '" + BeanReplacements.UNSUPPORTED_PROPERTY + "=warn'.");
                }
                LOG.warn(message);
            }
            this.replaceSingleton(container, replacement);
            references.forEach(reference -> reference.replace(() -> replacement));
        }

        /** Beans that are created later must get the new list too. Spring has no other way that keeps the beans which use it. */
        private void replaceSingleton(final Object container, final Object replacement) {
            final String name = owner.canonicalName(beanName);
            final Object singleton = owner.getSingleton(name);
            if (singleton instanceof FactoryBean<?>) {
                BeanReferences.getFields(singleton).stream().filter(field -> ReflectionUtils.getField(field, singleton) == container)
                        .forEach(field -> ReflectionUtils.setField(field, singleton, replacement));
            }
            for (final String fieldName : List.of("factoryBeanObjectCache", "singletonObjects")) {
                final Field field = ReflectionUtils.findField(DefaultListableBeanFactory.class, fieldName);
                if (field != null && field.trySetAccessible() && ReflectionUtils.getField(field, owner) instanceof Map<?, ?> objects) {
                    @SuppressWarnings("unchecked") final Map<String, Object> beans = (Map<String, Object>) objects;
                    beans.computeIfPresent(name, (key, value) -> value == container ? replacement : value);
                }
            }
            if (owner.getBean(beanName) != replacement) {
                throw new EasyExtensionTaskProcessingException(String.format("Nothing can be added to '%s', because its bean can't be replaced. Use '<bean>.<property>' for each bean that uses it.", beanName));
            }
        }
    }

    private record Key(DefaultListableBeanFactory owner, String target, String beanName, Object mapKey, String extensionId) {
    }

    private record Contribution(Target target, Object bean) {
    }

    private record Loading(Set<Key> used, Set<Key> added) {
    }

}

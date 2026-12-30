/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanDefinitionHolder;
import org.springframework.beans.factory.config.ConstructorArgumentValues;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.util.ReflectionUtils;
import org.springframework.util.StringUtils;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Finds the places where the beans of one application context hold a bean, and puts another bean there.
 * <p>
 * It looks at the created beans and not only at their definitions. So it does not matter if the bean was injected
 * through a property, a constructor or an annotation, and a list may have changed after it was created.
 */
class BeanReferences {

    private static final Logger LOG = LoggerFactory.getLogger(BeanReferences.class);

    private static final Set<String> MERGE_DIRECTIVES = Set.of("ListMergeDirective", "MapMergeDirective");

    private final DefaultListableBeanFactory beanFactory;

    /** All names by which the bean was injected */
    private final Set<String> names;

    private final Predicate<Object> isOld;

    private final boolean inUse;

    private final List<Place> places = new ArrayList<>();

    /** Beans that use the bean, but no place was found in them */
    private final Set<String> unsupported = new LinkedHashSet<>();

    private final Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());

    /**
     * @param names all names by which the bean was injected
     * @param isOld recognizes the bean
     * @param inUse <code>false</code> if another bean has already taken its place, so that most beans no longer hold it
     */
    BeanReferences(final DefaultListableBeanFactory beanFactory, final Set<String> names, final Predicate<Object> isOld, final boolean inUse) {
        this.beanFactory = beanFactory;
        this.names = names;
        this.isOld = isOld;
        this.inUse = inUse;
    }

    /**
     * Looks for all places. Nothing is changed yet.
     *
     * @param excluded names of beans that keep the bean, such as a replacement that calls the bean it replaces
     * @return this
     */
    BeanReferences find(final Set<String> excluded) {
        final Set<String> dependents = new LinkedHashSet<>();
        names.forEach(name -> dependents.addAll(Arrays.asList(beanFactory.getDependentBeans(name))));
        dependents.removeAll(excluded);
        dependents.stream().filter(name -> !this.isPrototype(name)).forEach(this::findInBean);
        // Last, because the same object can also be a bean of its own, and there more is known about it
        dependents.stream().filter(this::isPrototype).forEach(this::findInPrototype);
        return this;
    }

    private boolean isPrototype(final String beanName) {
        return beanFactory.containsBeanDefinition(beanName) && beanFactory.getMergedBeanDefinition(beanName).isPrototype();
    }

    /**
     * A new instance of a prototype gets the replacement when it is created. But other beans can hold instances that were created
     * before, for example in a map.
     */
    private void findInPrototype(final String beanName) {
        this.getInstances(beanName, beanFactory.getMergedBeanDefinition(beanName)).forEach(instance -> this.findInInstance(beanName, instance, Set.of()));
    }

    Set<String> getUnsupported() {
        return unsupported;
    }

    /**
     * @param replacement the other bean
     * @return the beans that can't hold it, because it has the wrong type for them
     */
    Set<String> notAccepting(final Object replacement) {
        final Set<String> result = new LinkedHashSet<>();
        places.stream().filter(place -> !place.accepts(replacement)).forEach(place -> result.add(place.beanName()));
        return result;
    }

    /**
     * @param replacement gives the other bean, for each place a new one if the bean is a prototype
     */
    void replace(final Supplier<Object> replacement) {
        for (final Place place : places) {
            final Object bean = replacement.get();
            if (place.accepts(bean)) {
                place.replace(bean);
            }
        }
    }

    private void findInBean(final String beanName) {
        final BeanDefinition definition = beanFactory.containsBeanDefinition(beanName) ? beanFactory.getMergedBeanDefinition(beanName) : null;
        final List<Object> instances = this.getInstances(beanName, definition);
        if (instances.isEmpty() && definition != null) {
            // It gets the replacement when it is created: a lazy bean, or one of a request
            return;
        }
        final int before = places.size();
        final Set<String> properties = this.getProperties(definition);
        instances.forEach(instance -> this.findInInstance(beanName, instance, properties));
        if (definition != null && MERGE_DIRECTIVES.stream().anyMatch(name -> String.valueOf(definition.getBeanClassName()).endsWith("." + name))) {
            // The directive has already put the bean into the list or the map that it depends on
            for (final String target : Objects.requireNonNullElse(definition.getDependsOn(), new String[0])) {
                this.getInstances(target, null).forEach(instance -> this.findInInstance(target, instance, Set.of()));
            }
        }
        if (places.size() > before || !inUse || names.contains(beanName)) {
            // Another replacement of the same bean holds the one that it has replaced, and keeps it
            return;
        }
        if (definition != null && (!properties.isEmpty() || this.isConstructorArgument(definition))) {
            unsupported.add(beanName);
        } else if (definition == null || !this.isOnlyDependsOn(definition)) {
            LOG.warn("Bean '{}' depends on '{}', but does not hold it in a field. If it has kept it elsewhere, it still uses the old one.", beanName, names);
        }
    }

    private boolean isOnlyDependsOn(final BeanDefinition definition) {
        return definition.getDependsOn() != null && Arrays.stream(definition.getDependsOn()).anyMatch(names::contains);
    }

    /** Never creates a bean */
    private List<Object> getInstances(final String beanName, final BeanDefinition definition) {
        final List<Object> instances = new ArrayList<>();
        if (beanFactory.containsSingleton(beanName)) {
            final Object singleton = beanFactory.getSingleton(beanName);
            if (singleton != null) {
                instances.add(singleton);
                if (singleton instanceof FactoryBean<?> factoryBean && factoryBean.isSingleton()) {
                    instances.add(beanFactory.getBean(beanName));
                }
            }
        } else if (definition == null ? !beanFactory.containsBeanDefinition(beanName) : definition.isPrototype()) {
            // Neither an inner bean nor an instance of a prototype is registered. The bean around it depends on it, and holds it.
            final Class<?> type = definition == null ? null : beanFactory.getType(beanName, false);
            for (final String outer : beanFactory.getDependentBeans(beanName)) {
                for (final Object instance : this.getInstances(outer, beanFactory.containsBeanDefinition(outer) ? beanFactory.getMergedBeanDefinition(outer) : null)) {
                    this.getHeldObjects(instance).stream().filter(held -> type == null || type.isInstance(held)).forEach(instances::add);
                }
            }
        }
        return instances;
    }

    private List<Object> getHeldObjects(final Object instance) {
        final List<Object> result = new ArrayList<>();
        final Object target = unwrap(instance);
        if (isContainer(target)) {
            result.addAll(getElements(target));
        } else {
            for (final Field field : getFields(target)) {
                final Object value = ReflectionUtils.getField(field, target);
                if (isContainer(value)) {
                    result.addAll(getElements(value));
                } else if (value != null) {
                    result.add(value);
                }
            }
        }
        result.removeIf(value -> value == null || isOld.test(value));
        return result;
    }

    private void findInInstance(final String beanName, final Object instance, final Set<String> properties) {
        final Object target = unwrap(instance);
        if (!visited.add(target)) {
            return;
        }
        if (isContainer(target)) {
            if (getElements(target).stream().anyMatch(isOld)) {
                places.add(new ElementPlace(beanName, target, null, null));
            }
            return;
        }
        final int before = places.size();
        for (final Field field : getFields(target)) {
            final Object value = ReflectionUtils.getField(field, target);
            if (value == null) {
                continue;
            }
            final boolean property = properties.contains(field.getName());
            if (isOld.test(value)) {
                places.add(new FieldPlace(beanName, target, field, property ? findSetter(target, field.getName(), value) : null));
            } else if (isContainer(value) && getElements(value).stream().anyMatch(isOld)) {
                places.add(new ElementPlace(beanName, target, field, property ? findSetter(target, field.getName(), value) : null));
            } else if (target.getClass().getSimpleName().equals("ModifyPopulatorList")) {
                // It has already added the populator to this converter
                this.findInInstance(beanName, value, Set.of());
            }
        }
        if (places.size() > before || !inUse || names.contains(beanName)) {
            return;
        }
        // A setter that keeps the bean somewhere else, for example in another object
        properties.forEach(property -> {
            final Object old = this.getReferenced(beanName, property);
            final Method setter = old == null ? null : findSetter(target, property, old);
            if (setter != null) {
                places.add(new SetterPlace(beanName, target, setter));
            }
        });
    }

    private Object getReferenced(final String beanName, final String property) {
        final Object value = Objects.requireNonNull(beanFactory.getMergedBeanDefinition(beanName).getPropertyValues().getPropertyValue(property)).getValue();
        return value instanceof RuntimeBeanReference reference && beanFactory.containsBean(reference.getBeanName()) ? beanFactory.getBean(reference.getBeanName()) : null;
    }

    private Set<String> getProperties(final BeanDefinition definition) {
        final Set<String> result = new LinkedHashSet<>();
        if (definition != null) {
            definition.getPropertyValues().forEach(property -> {
                if (this.refersToBean(property.getValue())) {
                    result.add(property.getName());
                }
            });
        }
        return result;
    }

    private boolean isConstructorArgument(final BeanDefinition definition) {
        final ConstructorArgumentValues arguments = definition.getConstructorArgumentValues();
        return arguments.getIndexedArgumentValues().values().stream().anyMatch(argument -> this.refersToBean(argument.getValue()))
                || arguments.getGenericArgumentValues().stream().anyMatch(argument -> this.refersToBean(argument.getValue()));
    }

    private boolean refersToBean(final Object value) {
        return switch (value) {
            case RuntimeBeanReference reference -> names.contains(reference.getBeanName());
            case BeanDefinitionHolder holder -> names.contains(holder.getBeanName());
            case Collection<?> collection -> collection.stream().anyMatch(this::refersToBean);
            case Map<?, ?> map -> map.values().stream().anyMatch(this::refersToBean);
            case null, default -> false;
        };
    }

    static Object unwrap(final Object instance) {
        Object result = instance;
        for (Object target = AopProxyUtils.getSingletonTarget(result); target != null; target = AopProxyUtils.getSingletonTarget(result)) {
            result = target;
        }
        return result;
    }

    static boolean isContainer(final Object value) {
        return value instanceof Collection || value instanceof Map || value instanceof Object[];
    }

    private static List<Object> getElements(final Object container) {
        try {
            return switch (container) {
                case Collection<?> collection -> new ArrayList<>(collection);
                case Map<?, ?> map -> new ArrayList<>(map.values());
                default -> Arrays.asList((Object[]) container);
            };
        } catch (final RuntimeException exception) {
            LOG.debug("Can't read the elements of a {}", container.getClass(), exception);
            return List.of();
        }
    }

    /**
     * The fields that can be read, also those of superclasses. The inner parts of Java itself are left out.
     */
    static List<Field> getFields(final Object target) {
        final List<Field> result = new ArrayList<>();
        for (Class<?> type = target.getClass(); type != null && !type.getName().startsWith("java."); type = type.getSuperclass()) {
            for (final Field field : type.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.getType().isPrimitive() && field.trySetAccessible()) {
                    result.add(field);
                }
            }
        }
        return result;
    }

    /**
     * @param value the setter must accept this value
     * @return the setter, or null
     */
    static Method findSetter(final Object target, final String property, final Object value) {
        final String name = "set" + StringUtils.capitalize(property);
        for (final Method method : ReflectionUtils.getUniqueDeclaredMethods(target.getClass())) {
            if (method.getName().equals(name) && !method.isBridge() && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isInstance(value) && method.trySetAccessible()) {
                return method;
            }
        }
        return null;
    }

    /** One place that holds the bean */
    private interface Place {

        String beanName();

        boolean accepts(Object replacement);

        void replace(Object replacement);
    }

    private record SetterPlace(String beanName, Object target, Method setter) implements Place {

        @Override
        public boolean accepts(final Object replacement) {
            return setter.getParameterTypes()[0].isInstance(replacement);
        }

        @Override
        public void replace(final Object replacement) {
            ReflectionUtils.invokeMethod(setter, target, replacement);
        }
    }

    private final class FieldPlace implements Place {

        private final String beanName;
        private final Object target;
        private final Field field;
        private final Method setter;

        private FieldPlace(final String beanName, final Object target, final Field field, final Method setter) {
            this.beanName = beanName;
            this.target = target;
            this.field = field;
            this.setter = setter;
        }

        @Override
        public String beanName() {
            return beanName;
        }

        @Override
        public boolean accepts(final Object replacement) {
            return isWritable(field) && field.getType().isInstance(replacement);
        }

        @Override
        public void replace(final Object replacement) {
            // The setter first, it can do more than to set the field
            if (setter != null && setter.getParameterTypes()[0].isInstance(replacement)) {
                ReflectionUtils.invokeMethod(setter, target, replacement);
            }
            final Object value = ReflectionUtils.getField(field, target);
            if (value != null && isOld.test(value)) {
                ReflectionUtils.setField(field, target, replacement);
            }
        }
    }

    private final class ElementPlace implements Place {

        private final String beanName;
        private final Object target;
        private final Field field;
        private final Method setter;

        /** Without a field, the target itself is the list or the map */
        private ElementPlace(final String beanName, final Object target, final Field field, final Method setter) {
            this.beanName = beanName;
            this.target = target;
            this.field = field;
            this.setter = setter;
        }

        @Override
        public String beanName() {
            return beanName;
        }

        @Override
        public boolean accepts(final Object replacement) {
            final Object container = this.getContainer();
            if (container instanceof Object[] array) {
                return array.getClass().getComponentType().isInstance(replacement);
            }
            // A list or a map that can't be changed is replaced as a whole, which needs a field
            return field != null ? isWritable(field) || isChangeable(container) : isChangeable(container);
        }

        private Object getContainer() {
            return field == null ? target : ReflectionUtils.getField(field, target);
        }

        @Override
        public void replace(final Object replacement) {
            Object container = this.getContainer();
            if (container == null) {
                return;
            }
            if (!this.replaceInPlace(container, replacement)) {
                container = this.copy(container, replacement);
                ReflectionUtils.setField(field, target, container);
            }
            if (setter != null) {
                ReflectionUtils.invokeMethod(setter, target, container);
            }
        }

        /** Other beans can share this list, so it is changed and not copied where that is possible */
        @SuppressWarnings("unchecked")
        private boolean replaceInPlace(final Object container, final Object replacement) {
            try {
                switch (container) {
                    case List<?> list -> {
                        for (int index = 0; index < list.size(); index++) {
                            if (isOld.test(list.get(index))) {
                                ((List<Object>) list).set(index, replacement);
                            }
                        }
                    }
                    case Map<?, ?> map -> {
                        for (final Map.Entry<?, ?> entry : map.entrySet()) {
                            if (isOld.test(entry.getValue())) {
                                ((Map.Entry<Object, Object>) entry).setValue(replacement);
                            }
                        }
                    }
                    case Object[] array -> {
                        for (int index = 0; index < array.length; index++) {
                            if (isOld.test(array[index])) {
                                Array.set(array, index, replacement);
                            }
                        }
                    }
                    default -> {
                        return false;
                    }
                }
                return true;
            } catch (final UnsupportedOperationException exception) {
                return false;
            }
        }

        private Object copy(final Object container, final Object replacement) {
            if (container instanceof Map<?, ?> map) {
                final Map<Object, Object> copy = new LinkedHashMap<>();
                map.forEach((key, value) -> copy.put(key, isOld.test(value) ? replacement : value));
                return copy;
            }
            final Collection<Object> copy = container instanceof Set ? new LinkedHashSet<>() : new ArrayList<>();
            ((Collection<?>) container).forEach(value -> copy.add(isOld.test(value) ? replacement : value));
            return copy;
        }
    }

    private static boolean isWritable(final Field field) {
        return !field.getDeclaringClass().isRecord() && !field.getDeclaringClass().isHidden();
    }

    @SuppressWarnings("unchecked")
    private static boolean isChangeable(final Object container) {
        try {
            switch (container) {
                case List<?> list when !list.isEmpty() -> ((List<Object>) list).set(0, list.getFirst());
                case Map<?, ?> map when !map.isEmpty() -> {
                    final Map.Entry<Object, Object> entry = (Map.Entry<Object, Object>) map.entrySet().iterator().next();
                    entry.setValue(entry.getValue());
                }
                default -> {
                    return false;
                }
            }
            return true;
        } catch (final UnsupportedOperationException exception) {
            return false;
        }
    }

}

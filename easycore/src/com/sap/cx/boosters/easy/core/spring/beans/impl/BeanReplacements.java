/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easy.core.spring.beans.ExtensionBeansHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanIsAbstractException;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ConfigurableApplicationContext;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Replaces beans by the beans of easy extensions, and brings them back.
 * <p>
 * Every application context has its own replacements. For each name there is a stack: the original bean at the bottom,
 * and above it one bean for each extension that has replaced it. The one on top is in use.
 */
class BeanReplacements implements ExtensionBeansHandler {

    private static final Logger LOG = LoggerFactory.getLogger(BeanReplacements.class);

    static final String UNSUPPORTED_PROPERTY = "easy.beans.alias.unsupported";

    private final Map<DefaultListableBeanFactory, Map<String, Stack>> replacements = new LinkedHashMap<>();

    /** For each extension that is being loaded, what it has replaced until now */
    private final Map<String, Loading> loadings = new HashMap<>();

    private final BooleanSupplier failIfUnsupported;

    /**
     * @param failIfUnsupported <code>true</code> if a bean must not be replaced when some beans would keep the old one
     */
    BeanReplacements(final BooleanSupplier failIfUnsupported) {
        this.failIfUnsupported = failIfUnsupported;
    }

    /**
     * Registers the alias, and gives the bean to all created beans that hold the one which had this name before.
     *
     * @param beanFactory the beans of one application context
     * @param beanName    the bean of the extension
     * @param alias       the name of the bean to replace
     * @param extensionId the id of the extension
     */
    synchronized void replace(final DefaultListableBeanFactory beanFactory, final String beanName, final String alias, final String extensionId) {
        this.forgetClosedContexts();
        final Map<String, Stack> stacks = replacements.computeIfAbsent(beanFactory, factory -> new LinkedHashMap<>());
        final boolean firstReplacement = !stacks.containsKey(alias);
        final Stack stack = stacks.computeIfAbsent(alias, name -> this.createStack(beanFactory, name, extensionId));
        final List<Replacement> entries = stack.entries();
        final int index = stack.indexOf(extensionId);
        final boolean reload = index > 0;
        try {
            // Its definition has discarded the replacements that were created with the old bean. The ones below come first
            this.createDiscarded(beanFactory, alias, stack, 1, reload ? index : entries.size());
            discardIfTooEarly(beanFactory, beanName, reload ? entries.subList(index, entries.size()) : List.of());
            // The bean can refer to the one that it replaces by this name, also when it is loaded again
            pointAlias(beanFactory, alias, reload ? entries.get(index - 1) : entries.getLast());
            final Replacement replacement = this.createReplacement(beanFactory, beanName, extensionId);
            final Replacement old = reload ? entries.get(index) : entries.getLast();

            this.exchange(beanFactory, alias, stack, old, replacement, replacement::bean, failIfUnsupported.getAsBoolean());

            if (reload) {
                entries.set(index, replacement);
                stack.addFormer(old.bean());
                this.createDiscarded(beanFactory, alias, stack, index + 1, entries.size());
            } else {
                entries.add(replacement);
            }
            final Loading loading = loadings.get(extensionId);
            if (loading != null) {
                loading.used.add(new Key(beanFactory, alias));
                if (!reload) {
                    loading.added.add(new Key(beanFactory, alias));
                }
            }
        } catch (final RuntimeException exception) {
            if (firstReplacement) {
                stacks.remove(alias);
            }
            throw exception;
        } finally {
            pointAlias(beanFactory, alias, entries.getLast());
        }
    }

    /**
     * Called before an extension defines a bean again that others have replaced. Their beans were made for the old one and can have
     * its old classes, so they give the name back. They replace the new bean when they are loaded again, which follows. If the
     * extension can't be loaded, they get the name back at the end.
     */
    synchronized void giveBack(final DefaultListableBeanFactory beanFactory, final String beanName, final String extensionId) {
        final Stack stack = this.getStack(beanFactory, beanName);
        if (stack == null || !stack.entries().getFirst().beanName().equals(beanName)) {
            return;
        }
        final Loading loading = loadings.get(extensionId);
        // Also in the web contexts, where the original bean is the one of the core context
        for (final Map.Entry<DefaultListableBeanFactory, Map<String, Stack>> stacks : List.copyOf(replacements.entrySet())) {
            final Stack other = stacks.getValue().get(beanName);
            if (other != stack && (other == null || other.parent() != stack)) {
                continue;
            }
            final List<Replacement> entries = List.copyOf(other.entries());
            for (final Replacement replacement : entries.subList(1, entries.size()).reversed()) {
                if (!replacement.extensionId().equals(extensionId)) {
                    this.restore(stacks.getKey(), beanName, replacement.extensionId());
                    if (loading != null) {
                        loading.givenBack.addFirst(new GivenBack(stacks.getKey(), beanName, replacement.beanName(), replacement.extensionId()));
                    }
                }
            }
        }
    }

    /**
     * When a bean is defined again, Spring also discards all beans that were created with it. Among them can be the replacements of
     * other extensions, which are not loaded again. They must be created here, from the bottom to the top, while the name still
     * belongs to the one below. Otherwise the next getBean() creates them, when the name is already their own: they would get
     * themselves as the bean that they have replaced, and call themselves forever.
     *
     * @param from the first position in the stack
     * @param to   the position after the last one
     */
    private void createDiscarded(final DefaultListableBeanFactory beanFactory, final String alias, final Stack stack, final int from, final int to) {
        final List<Replacement> entries = stack.entries();
        for (int index = from; index < to; index++) {
            final Replacement old = entries.get(index);
            if (old.bean() == null || !old.singleton() || isPresent(beanFactory, old)) {
                continue;
            }
            try {
                if (beanFactory.containsSingleton(old.beanName())) {
                    // Somebody has asked for it too early
                    beanFactory.destroySingleton(old.beanName());
                }
                pointAlias(beanFactory, alias, entries.get(index - 1));
                final Replacement replacement = this.createReplacement(beanFactory, old.beanName(), old.extensionId());
                this.exchange(beanFactory, alias, stack, old, replacement, replacement::bean, false);
                entries.set(index, replacement);
                stack.addFormer(old.bean());
            } catch (final RuntimeException exception) {
                // For example, it still has the classes of an old version, and its extension is loaded again after this one
                LOG.warn("Bean '{}' of extension '{}' was discarded and could not be created again. Reload the extension if this does not follow.",
                        old.beanName(), old.extensionId(), exception);
            } finally {
                pointAlias(beanFactory, alias, entries.getLast());
            }
        }
    }

    /** A bean that was created before this name was its own can have itself, or a bean above it, as the one that it replaces. */
    private static void discardIfTooEarly(final DefaultListableBeanFactory beanFactory, final String beanName, final List<Replacement> above) {
        final Set<String> names = new LinkedHashSet<>(Set.of(beanName));
        above.forEach(entry -> names.add(entry.beanName()));
        if (beanFactory.containsSingleton(beanName) && names.stream().anyMatch(name -> List.of(beanFactory.getDependentBeans(name)).contains(beanName))) {
            beanFactory.destroySingleton(beanName);
        }
    }

    private static boolean isPresent(final DefaultListableBeanFactory beanFactory, final Replacement replacement) {
        final String name = replacement.beanName();
        // The bean of a parent context is looked up there
        final boolean created = beanFactory.containsSingleton(name) || !beanFactory.containsLocalBean(name) && beanFactory.containsBean(name);
        return created && beanFactory.getBean(name) == replacement.bean();
    }

    /**
     * An extension has failed after it has defined its bean again. All others still hold the bean from before, so its name also gets
     * it back.
     */
    private static void keepOld(final DefaultListableBeanFactory beanFactory, final Replacement replacement) {
        if (replacement.bean() != null && replacement.singleton() && beanFactory.containsLocalBean(replacement.beanName()) && !isPresent(beanFactory, replacement)) {
            beanFactory.destroySingleton(replacement.beanName());
            beanFactory.registerSingleton(replacement.beanName(), replacement.bean());
        }
    }

    private void takeAgain(final GivenBack given) {
        try {
            this.replace(given.beanFactory(), given.beanName(), given.alias(), given.extensionId());
        } catch (final RuntimeException exception) {
            LOG.error("Bean '{}' of extension '{}' can't replace bean '{}' any more. Reload the extension.", given.beanName(), given.extensionId(), given.alias(), exception);
        }
    }

    /**
     * Takes back the replacement that is in use.
     */
    synchronized void restore(final DefaultListableBeanFactory beanFactory, final String alias) {
        final Stack stack = this.getStack(beanFactory, alias);
        if (stack == null) {
            LOG.debug("Bean '{}' was not replaced. It can't be restored.", alias);
            return;
        }
        this.restore(beanFactory, alias, stack.entries().getLast().extensionId());
    }

    /**
     * Takes back what one extension has put in the place of a bean. The bean that is in use only changes if it was this one.
     */
    synchronized void restore(final DefaultListableBeanFactory beanFactory, final String alias, final String extensionId) {
        final Stack stack = this.getStack(beanFactory, alias);
        final int index = stack == null ? -1 : stack.indexOf(extensionId);
        if (index < 1) {
            LOG.debug("Extension '{}' has not replaced bean '{}'. It can't be restored.", extensionId, alias);
            return;
        }
        final List<Replacement> entries = stack.entries();
        final Replacement old = entries.get(index);
        final Replacement previous = entries.get(index - 1);
        final boolean inUse = index == entries.size() - 1;
        final Supplier<Object> bean = previous.singleton() || !inUse ? previous::bean : () -> beanFactory.getBean(alias);
        if (inUse) {
            pointAlias(beanFactory, alias, previous);
        }
        try {
            // If another extension has wrapped the bean, then it now wraps the previous one
            this.exchange(beanFactory, alias, stack, old, previous, bean, false);
        } finally {
            entries.remove(index);
            stack.addFormer(old.bean());
            if (entries.size() == 1) {
                replacements.get(beanFactory).remove(alias);
            }
        }
        LOG.info("Bean '{}' of extension '{}' no longer replaces bean '{}'.", old.beanName(), extensionId, alias);
    }

    @Override
    public synchronized void startLoading(final String extensionId) {
        loadings.put(extensionId, new Loading(new HashSet<>(), new HashSet<>(), new ArrayList<>()));
    }

    @Override
    public synchronized void finishLoading(final String extensionId, final boolean successful) {
        final Loading loading = loadings.remove(extensionId);
        if (loading != null) {
            this.restoreAll(extensionId, key -> successful ? !loading.used.contains(key) : loading.added.contains(key));
            if (!successful) {
                loading.givenBack.forEach(this::takeAgain);
            }
            // The extension can also have discarded replacements of beans that it does not replace itself
            replacements.forEach((beanFactory, stacks) -> stacks.forEach((alias, stack) -> {
                final int index = stack.indexOf(extensionId);
                if (!successful && index > 0) {
                    keepOld(beanFactory, stack.entries().get(index));
                }
                this.createDiscarded(beanFactory, alias, stack, 1, stack.entries().size());
            }));
        }
    }

    @Override
    public synchronized void unload(final String extensionId) {
        this.restoreAll(extensionId, key -> true);
    }

    private void restoreAll(final String extensionId, final Predicate<Key> condition) {
        this.forgetClosedContexts();
        final List<Key> keys = new ArrayList<>();
        replacements.forEach((beanFactory, stacks) -> stacks.forEach((alias, stack) -> {
            final Key key = new Key(beanFactory, alias);
            if (stack.indexOf(extensionId) > 0 && condition.test(key)) {
                keys.add(key);
            }
        }));
        for (final Key key : keys) {
            try {
                this.restore(key.beanFactory(), key.alias(), extensionId);
            } catch (final RuntimeException exception) {
                // The others must still be restored
                LOG.error("Bean '{}' could not be restored completely after extension '{}'.", key.alias(), extensionId, exception);
            }
        }
    }

    /**
     * @param fail if a bean would keep the old one, then fail before anything is changed
     */
    private void exchange(final DefaultListableBeanFactory beanFactory, final String alias, final Stack stack,
                          final Replacement old, final Replacement replacement, final Supplier<Object> bean, final boolean fail) {
        if (old.bean() == null || replacement.bean() == null || old.bean() == replacement.bean()) {
            // A new name, or an abstract bean: nobody holds it
            return;
        }
        final Set<String> names = stack.getNames();
        names.add(replacement.beanName());

        final BeanReferences references = new BeanReferences(beanFactory, names, stack.getMatcher(old), old == stack.entries().getLast()).find(Set.of(replacement.beanName()));
        final Set<String> keeping = new LinkedHashSet<>(references.getUnsupported());
        keeping.addAll(references.notAccepting(replacement.bean()));
        if (!keeping.isEmpty()) {
            final String message = String.format("Bean '%s' can't take the place of '%s' (%s) in these beans, they keep the old one: %s.",
                    replacement.beanName(), alias, old.bean().getClass().getName(), String.join(", ", keeping));
            if (fail) {
                throw new EasyExtensionTaskProcessingException(message + " Nothing was replaced. To replace it only in the other beans, set '" + UNSUPPORTED_PROPERTY + "=warn'.");
            }
            LOG.warn(message);
        }
        references.replace(bean);
    }

    private Stack createStack(final DefaultListableBeanFactory beanFactory, final String alias, final String extensionId) {
        final Stack parent = beanFactory.containsLocalBean(alias) || beanFactory.isAlias(alias) ? null : this.getStackOfParent(beanFactory, alias);
        final Replacement original;
        if (parent == null) {
            original = this.getOriginal(beanFactory, alias);
        } else {
            // The parent context comes first, so the bean may already be replaced there
            final int index = parent.indexOf(extensionId);
            final Replacement previous = index > 0 ? parent.entries().get(index - 1) : parent.entries().getLast();
            original = new Replacement(null, alias, parent.getNames(), previous.bean(), previous.singleton());
        }
        return new Stack(new ArrayList<>(List.of(original)), new ArrayList<>(), parent);
    }

    private Stack getStackOfParent(final DefaultListableBeanFactory beanFactory, final String alias) {
        for (BeanFactory parent = beanFactory.getParentBeanFactory(); parent != null; ) {
            final BeanFactory factory = parent instanceof ConfigurableApplicationContext context ? context.getBeanFactory() : parent;
            if (!(factory instanceof DefaultListableBeanFactory listable)) {
                return null;
            }
            final Stack stack = this.getStack(listable, alias);
            if (stack != null || listable.containsLocalBean(alias)) {
                return stack;
            }
            parent = listable.getParentBeanFactory();
        }
        return null;
    }

    private Replacement getOriginal(final DefaultListableBeanFactory beanFactory, final String alias) {
        final Set<String> names = new LinkedHashSet<>(Arrays.asList(beanFactory.getAliases(alias)));
        names.add(alias);
        final String beanName = beanFactory.canonicalName(alias);
        names.add(beanName);
        return beanFactory.containsBean(alias) ? this.createReplacement(beanFactory, alias, null, beanName, names)
                : new Replacement(null, beanName, names, null, true);
    }

    private Replacement createReplacement(final DefaultListableBeanFactory beanFactory, final String name, final String extensionId) {
        return this.createReplacement(beanFactory, name, Objects.requireNonNullElse(extensionId, ""), beanFactory.canonicalName(name), Set.of(name));
    }

    private Replacement createReplacement(final DefaultListableBeanFactory beanFactory, final String name, final String extensionId, final String beanName, final Set<String> names) {
        try {
            return new Replacement(extensionId, beanName, names, beanFactory.getBean(name), beanFactory.isSingleton(name));
        } catch (final BeanIsAbstractException exception) {
            // Only a template for other beans, there is no instance
            return new Replacement(extensionId, beanName, names, null, true);
        }
    }

    private static void pointAlias(final DefaultListableBeanFactory beanFactory, final String alias, final Replacement replacement) {
        if (!replacement.beanName().equals(alias)) {
            beanFactory.registerAlias(replacement.beanName(), alias);
        } else if (beanFactory.isAlias(alias)) {
            // The name belongs to the bean itself, or to one of the parent context
            beanFactory.removeAlias(alias);
        }
    }

    private Stack getStack(final DefaultListableBeanFactory beanFactory, final String alias) {
        return replacements.getOrDefault(beanFactory, Map.of()).get(alias);
    }

    /** A closed context has no beans any more. This service can live longer, for example during an initialization. */
    private void forgetClosedContexts() {
        replacements.keySet().removeIf(beanFactory -> beanFactory.getSingletonCount() == 0);
    }

    /**
     * @param entries the original bean, and above it one for each extension
     * @param formers beans that were here before. A context that started later can still hold one of its parent.
     * @param parent  the stack of the parent context, if the original bean comes from there
     */
    private record Stack(List<Replacement> entries, List<WeakReference<Object>> formers, Stack parent) {

        private int indexOf(final String extensionId) {
            final String id = Objects.requireNonNullElse(extensionId, "");
            for (int index = 1; index < entries.size(); index++) {
                if (entries.get(index).extensionId().equals(id)) {
                    return index;
                }
            }
            return -1;
        }

        private void addFormer(final Object bean) {
            formers.removeIf(former -> former.get() == null);
            formers.add(new WeakReference<>(bean));
        }

        private Set<String> getNames() {
            final Set<String> names = new LinkedHashSet<>(entries.getFirst().names());
            entries.forEach(entry -> names.add(entry.beanName()));
            return names;
        }

        private Predicate<Object> getMatcher(final Replacement old) {
            final Predicate<Object> matcher = old.matcher();
            return parent != null && old == entries.getFirst() ? matcher.or(parent::contains) : matcher;
        }

        private boolean contains(final Object bean) {
            return bean != null && (entries.stream().anyMatch(entry -> entry.bean() == bean) || formers.stream().anyMatch(former -> former.get() == bean)
                    || parent != null && parent.contains(bean));
        }
    }

    /**
     * @param extensionId <code>null</code> for the original bean
     * @param bean        <code>null</code> if there is no instance
     */
    private record Replacement(String extensionId, String beanName, Set<String> names, Object bean, boolean singleton) {

        /** Each bean has its own instance of a prototype, so these can only be recognized by their class */
        private Predicate<Object> matcher() {
            final Object target = BeanReferences.unwrap(bean);
            return singleton ? value -> value == bean : value -> value != null && BeanReferences.unwrap(value).getClass() == target.getClass();
        }
    }

    private record Key(DefaultListableBeanFactory beanFactory, String alias) {
    }

    private record Loading(Set<Key> used, Set<Key> added, List<GivenBack> givenBack) {
    }

    private record GivenBack(DefaultListableBeanFactory beanFactory, String alias, String beanName, String extensionId) {
    }

}

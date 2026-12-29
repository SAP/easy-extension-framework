/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.spring.beans.impl;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * A map that can be changed while others read it. It keeps the order of its entries.
 */
class CopyOnWriteMap extends AbstractMap<Object, Object> {

    private volatile Map<Object, Object> content;

    CopyOnWriteMap(final Map<?, ?> content) {
        this.content = new LinkedHashMap<>(content);
    }

    @Override
    public Object get(final Object key) {
        return content.get(key);
    }

    @Override
    public boolean containsKey(final Object key) {
        return content.containsKey(key);
    }

    @Override
    public int size() {
        return content.size();
    }

    @Override
    public synchronized Object put(final Object key, final Object value) {
        final Map<Object, Object> copy = new LinkedHashMap<>(content);
        final Object previous = copy.put(key, value);
        content = copy;
        return previous;
    }

    @Override
    public synchronized Object remove(final Object key) {
        final Map<Object, Object> copy = new LinkedHashMap<>(content);
        final Object previous = copy.remove(key);
        content = copy;
        return previous;
    }

    @Override
    public synchronized void clear() {
        content = new LinkedHashMap<>();
    }

    /** The entries as they are now. A change of an entry changes the map. */
    @Override
    public Set<Entry<Object, Object>> entrySet() {
        final Set<Entry<Object, Object>> entries = new LinkedHashSet<>();
        content.forEach((key, value) -> entries.add(new SimpleEntry<>(key, value) {
            @Override
            public Object setValue(final Object newValue) {
                CopyOnWriteMap.this.put(key, newValue);
                return super.setValue(newValue);
            }
        }));
        return new AbstractSet<>() {
            @Override
            public Iterator<Entry<Object, Object>> iterator() {
                final Iterator<Entry<Object, Object>> iterator = entries.iterator();
                return new Iterator<>() {
                    private Entry<Object, Object> current;

                    @Override
                    public boolean hasNext() {
                        return iterator.hasNext();
                    }

                    @Override
                    public Entry<Object, Object> next() {
                        current = iterator.next();
                        return current;
                    }

                    @Override
                    public void remove() {
                        iterator.remove();
                        CopyOnWriteMap.this.remove(current.getKey());
                    }
                };
            }

            @Override
            public int size() {
                return entries.size();
            }
        };
    }

}

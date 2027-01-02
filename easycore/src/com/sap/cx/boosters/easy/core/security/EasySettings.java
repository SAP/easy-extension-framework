/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Splits the settings of an easy extension into those that may be shown and those that are secret.
 * <p>
 * A setting is secret if its schema has <code>"format": "password"</code> or <code>"writeOnly": true</code>, or if its name
 * says so. Many schemas do not mark their keys, so the name counts too.
 */
public final class EasySettings {

    private static final Pattern SECRET_NAME = Pattern.compile(
            "password|passwd|passphrase|pwd|secret|token|credential|(api|access|private|client|encryption|signing)[-_ .]?key", Pattern.CASE_INSENSITIVE);

    /** What a schema can have that is a value of the setting */
    private static final Set<String> VALUES_IN_SCHEMA = Set.of("default", "const", "enum", "example", "examples");

    /** What has a schema for each name */
    private static final Set<String> NAMED_SCHEMAS = Set.of("properties", "patternProperties", "definitions", "$defs", "dependentSchemas");

    private static final int MAX_REFERENCES = 10;

    private final Map<String, Object> rootSchema;
    private final Set<String> hiddenNames = new TreeSet<>();
    private final Set<String> secretValues = new TreeSet<>();
    private final Map<String, Object> visible;

    /**
     * @param schema        the schema of the settings, may be null
     * @param configuration the settings, may be null
     */
    public EasySettings(final Map<String, Object> schema, final Map<String, Object> configuration) {
        this.rootSchema = schema;
        this.visible = null == configuration ? null : this.visibleMap(configuration, this.expand(schema, 0), "");
    }

    /**
     * @return the settings without those that are secret, null if there are no settings
     */
    public Map<String, Object> getVisible() {
        return visible;
    }

    /**
     * @return the names of the settings that are left out. The name of a setting in another one is <code>outer.inner</code>.
     */
    public Set<String> getHiddenNames() {
        return hiddenNames;
    }

    /**
     * @return the values of the settings that are left out
     */
    public Set<String> getSecretValues() {
        return secretValues;
    }

    /**
     * @return the schema without the values that it names for secret settings, null if there is no schema
     */
    public Map<String, Object> getVisibleSchema() {
        return null == rootSchema ? null : this.visibleSchema(rootSchema, false);
    }

    /**
     * Adds stored values to new settings that do not have them.
     *
     * @param settings the new settings, they stay as they are
     * @param stored   the stored settings, may be null
     * @param names    the names of the settings to keep, as {@link #getHiddenNames()} has them. A setting in a list can't be kept
     * @return the new settings with the stored values
     */
    public static Map<String, Object> keep(final Map<String, Object> settings, final Map<String, Object> stored, final Set<String> names) {
        final Map<String, Object> result = new LinkedHashMap<>(settings);
        if (null != stored) {
            names.forEach(name -> keep(result, stored, name));
        }
        return result;
    }

    private static void keep(final Map<String, Object> settings, final Map<?, ?> stored, final String path) {
        if (stored.containsKey(path)) {
            settings.putIfAbsent(path, stored.get(path));
            return;
        }
        final String outer = StringUtils.substringBefore(path, ".");
        if (!outer.equals(path) && stored.get(outer) instanceof Map<?, ?> storedInner) {
            final Map<String, Object> inner = new LinkedHashMap<>();
            if (settings.get(outer) instanceof Map<?, ?> newInner) {
                newInner.forEach((key, value) -> inner.put(String.valueOf(key), value));
            }
            keep(inner, storedInner, StringUtils.substringAfter(path, "."));
            settings.put(outer, inner);
        }
    }

    private Map<String, Object> visibleMap(final Map<?, ?> values, final List<Map<?, ?>> schemas, final String path) {
        final Map<String, Object> result = new LinkedHashMap<>();
        values.forEach((key, value) -> {
            final String name = String.valueOf(key);
            final List<Map<?, ?>> valueSchemas = this.schemasOf(name, schemas);
            // An empty value is no secret, and must not look like a stored one
            final boolean empty = null == value || "".equals(value);
            if (!empty && (SECRET_NAME.matcher(name).find() || valueSchemas.stream().anyMatch(EasySettings::isSecret))) {
                hiddenNames.add(path + name);
                this.collectValues(value);
            } else {
                result.put(name, this.visibleValue(value, valueSchemas, path + name));
            }
        });
        return result;
    }

    private Object visibleValue(final Object value, final List<Map<?, ?>> schemas, final String path) {
        if (value instanceof Map<?, ?> map) {
            return this.visibleMap(map, schemas, path + ".");
        }
        if (value instanceof List<?> list) {
            final List<Map<?, ?>> itemSchemas = new ArrayList<>();
            schemas.forEach(schema -> {
                itemSchemas.addAll(this.expand(schema.get("items"), 0));
                if (schema.get("prefixItems") instanceof List<?> items) {
                    items.forEach(item -> itemSchemas.addAll(this.expand(item, 0)));
                }
            });
            if (itemSchemas.stream().anyMatch(EasySettings::isSecret)) {
                hiddenNames.add(path);
                this.collectValues(value);
                return List.of();
            }
            return list.stream().map(item -> this.visibleValue(item, itemSchemas, path)).toList();
        }
        return value;
    }

    private void collectValues(final Object value) {
        switch (value) {
            case Map<?, ?> map -> map.values().forEach(this::collectValues);
            case List<?> list -> list.forEach(this::collectValues);
            case null -> { }
            default -> secretValues.add(value.toString());
        }
    }

    private List<Map<?, ?>> schemasOf(final String name, final List<Map<?, ?>> schemas) {
        final List<Map<?, ?>> result = new ArrayList<>();
        for (final Map<?, ?> schema : schemas) {
            if (schema.get("properties") instanceof Map<?, ?> properties) {
                result.addAll(this.expand(properties.get(name), 0));
            }
            if (schema.get("patternProperties") instanceof Map<?, ?> patterns) {
                patterns.forEach((pattern, patternSchema) -> {
                    if (matches(String.valueOf(pattern), name)) {
                        result.addAll(this.expand(patternSchema, 0));
                    }
                });
            }
            result.addAll(this.expand(schema.get("additionalProperties"), 0));
        }
        return result;
    }

    /**
     * A schema and all those that it refers to or is made of.
     */
    private List<Map<?, ?>> expand(final Object node, final int depth) {
        if (!(node instanceof Map<?, ?> schema) || depth > MAX_REFERENCES) {
            return List.of();
        }
        final List<Map<?, ?>> result = new ArrayList<>(List.of(schema));
        if (schema.get("$ref") instanceof String reference) {
            result.addAll(this.expand(this.resolve(reference), depth + 1));
        }
        for (final String parts : List.of("allOf", "anyOf", "oneOf")) {
            if (schema.get(parts) instanceof List<?> list) {
                list.forEach(part -> result.addAll(this.expand(part, depth + 1)));
            }
        }
        for (final String part : List.of("if", "then", "else")) {
            result.addAll(this.expand(schema.get(part), depth + 1));
        }
        return result;
    }

    private Object resolve(final String reference) {
        if (!reference.startsWith("#/")) {
            return null;
        }
        Object node = rootSchema;
        for (final String name : reference.substring(2).split("/")) {
            node = node instanceof Map<?, ?> map ? map.get(name.replace("~1", "/").replace("~0", "~")) : null;
        }
        return node;
    }

    private static boolean matches(final String pattern, final String name) {
        try {
            return Pattern.compile(pattern).matcher(name).find();
        } catch (final PatternSyntaxException exception) {
            // A schema can have a pattern that Java does not know. Then its schema counts, so nothing is shown that it marks as secret
            return true;
        }
    }

    private static boolean isSecret(final Map<?, ?> schema) {
        return "password".equals(schema.get("format")) || Boolean.TRUE.equals(schema.get("writeOnly"));
    }

    private Map<String, Object> visibleSchema(final Map<?, ?> schema, final boolean secretName) {
        final boolean secret = secretName || this.expand(schema, 0).stream().anyMatch(EasySettings::isSecret);
        final Map<String, Object> result = new LinkedHashMap<>();
        schema.forEach((key, value) -> {
            final String name = String.valueOf(key);
            if (VALUES_IN_SCHEMA.contains(name)) {
                if (!secret) {
                    // The default of an object can have a value for a secret setting in it
                    result.put(name, new EasySettings(rootSchema, null).visibleValue(value, this.expand(schema, 0), ""));
                }
            } else if (NAMED_SCHEMAS.contains(name) && value instanceof Map<?, ?> schemas) {
                final Map<String, Object> visibleSchemas = new LinkedHashMap<>();
                schemas.forEach((child, childSchema) -> visibleSchemas.put(String.valueOf(child),
                        this.visibleSchemaPart(childSchema, secret || SECRET_NAME.matcher(String.valueOf(child)).find())));
                result.put(name, visibleSchemas);
            } else {
                result.put(name, this.visibleSchemaPart(value, secret));
            }
        });
        return result;
    }

    private Object visibleSchemaPart(final Object part, final boolean secret) {
        if (part instanceof Map<?, ?> schema) {
            return this.visibleSchema(schema, secret);
        }
        return part instanceof List<?> list ? list.stream().map(item -> this.visibleSchemaPart(item, secret)).toList() : part;
    }
}

/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.configuration.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.configuration.provider.EasyConfigurationSchemaProvider;
import com.sap.cx.boosters.easy.core.configuration.service.EasyConfigurationSchemaService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DefaultEasyConfigurationSchemaService implements EasyConfigurationSchemaService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyConfigurationSchemaService.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{(\\w+)}");

    private List<EasyConfigurationSchemaProvider> easyConfigurationSchemaProviders;

    @Override
    public Map<String, Object> getVariables() {

        final Map<String, Object> variables = new HashMap<>();

        for (final EasyConfigurationSchemaProvider configurationSchemaProvider : easyConfigurationSchemaProviders) {
            variables.putAll(configurationSchemaProvider.getVariables());
        }

        return variables;
    }

    @Override
    public Map<String, Object> getResolvedSchema(final EasyExtensionModel extension) throws JsonProcessingException {
        final String schema = extension.getConfigurationSchema();
        if (StringUtils.isEmpty(schema)) {
            return null;
        }
        final Map<String, Object> parsed = OBJECT_MAPPER.readValue(schema, new TypeReference<LinkedHashMap<String, Object>>() {
        });
        // Most schemas have no placeholder, and then the providers need not read all sites, catalogs and so on
        return PLACEHOLDER.matcher(schema).find() ? resolveMap(parsed, getVariables()) : parsed;
    }

    private Map<String, Object> resolveMap(final Map<?, ?> map, final Map<String, Object> variables) {
        final Map<String, Object> resolved = new LinkedHashMap<>();
        map.forEach((key, value) -> resolved.put(String.valueOf(key), resolveValue(value, variables)));
        return resolved;
    }

    private Object resolveValue(final Object value, final Map<String, Object> variables) {
        return switch (value) {
            case Map<?, ?> map -> resolveMap(map, variables);
            case List<?> list -> resolveList(list, variables);
            case String text -> {
                final List<Object> values = valuesFor(text, variables);
                // Outside a list there is only room for one value
                yield values != null && values.size() == 1 ? values.getFirst() : resolveText(text, variables);
            }
            case null, default -> value;
        };
    }

    private List<Object> resolveList(final List<?> list, final Map<String, Object> variables) {
        final List<Object> resolved = new ArrayList<>();
        for (final Object item : list) {
            final List<Object> values = item instanceof String text ? valuesFor(text, variables) : null;
            if (values != null) {
                resolved.addAll(values);
            } else {
                resolved.add(resolveValue(item, variables));
            }
        }
        return resolved;
    }

    /**
     * Gets the values if the whole text is one known placeholder, otherwise null.
     */
    private List<Object> valuesFor(final String text, final Map<String, Object> variables) {
        final Matcher matcher = PLACEHOLDER.matcher(text);
        if (!matcher.matches() || variables.get(matcher.group(1)) == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue("[" + variables.get(matcher.group(1)) + "]", new TypeReference<ArrayList<Object>>() {
            });
        } catch (JsonProcessingException exception) {
            LOG.warn("The values for the placeholder '{}' are not a list of JSON values.", text, exception);
            return null;
        }
    }

    private String resolveText(final String text, final Map<String, Object> variables) {
        // One pass, so a value that looks like a placeholder is not replaced again
        return PLACEHOLDER.matcher(text).replaceAll(match -> {
            final Object value = variables.get(match.group(1));
            if (value == null) {
                LOG.warn("Unknown placeholder '{}' in a configuration schema.", match.group());
            }
            return Matcher.quoteReplacement(value == null ? match.group() : value.toString());
        });
    }

    public void setEasyConfigurationSchemaProviders(final List<EasyConfigurationSchemaProvider> easyConfigurationSchemaProviders) {
        this.easyConfigurationSchemaProviders = easyConfigurationSchemaProviders;
    }

}

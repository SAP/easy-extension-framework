/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.cache;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import groovy.json.JsonOutput;
import org.apache.commons.codec.digest.DigestUtils;

/**
 * Cache key for EasyRest response caching, built from the EasyRest context.
 * Replaces the misnamed {@code EastRestResponseCacheKey}.
 */
public class EasyRestResponseCacheKey {

    /** The request headers that change an answer. Others, such as User-Agent, would make each key different. */
    private static final Set<String> HEADERS = Set.of("accept", "accept-language", "authorization");

    private final EasyRestContext context;
    private final String user;

    public EasyRestResponseCacheKey(EasyRestContext context, String user) {
        this.context = context;
        this.user = user;
    }

    public String getKey() {
        return toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EasyRestResponseCacheKey that = (EasyRestResponseCacheKey) o;
        return Objects.equals(context, that.context) && Objects.equals(user, that.user);
    }

    @Override
    public int hashCode() {
        return Objects.hash(context, user);
    }

    /**
     * The name of the service and a hash of all that an answer can depend on. Each part goes in with its length, so two
     * different requests never have the same text before the hash.
     */
    @Override
    public String toString() {
        if (context == null) {
            return "null-context";
        }
        final var content = new StringBuilder();
        append(content, user);
        final EasyRestModel easyRest = context.getEasyRest();
        append(content, easyRest == null ? null : String.valueOf(easyRest.getMethod()));
        append(content, context.getPath());
        final Map<String, String[]> values = context.getParametersValues();
        append(content, String.valueOf(values.size()));
        values.forEach((name, all) -> {
            append(content, name);
            append(content, String.valueOf(all == null ? 0 : all.length));
            if (all != null) {
                Arrays.stream(all).forEach(value -> append(content, value));
            }
        });
        // The first value of each parameter, also for a caller that sets only these
        append(content, context.getParameters());
        append(content, context.getPathParameters());
        append(content, headers(context.getRequestHeaders()));
        append(content, context.getBody() == null ? null : JsonOutput.toJson(context.getBody()));
        return (easyRest == null ? "" : easyRest.getName()) + "#" + DigestUtils.sha256Hex(content.toString());
    }

    private static Map<String, String> headers(final Map<String, String> requestHeaders) {
        final Map<String, String> headers = new TreeMap<>();
        if (requestHeaders != null) {
            requestHeaders.forEach((name, value) -> {
                final String lowerCaseName = name.toLowerCase(Locale.ENGLISH);
                if (HEADERS.contains(lowerCaseName)) {
                    headers.put(lowerCaseName, value);
                }
            });
        }
        return headers;
    }

    private static void append(final StringBuilder content, final Map<String, String> map) {
        final Map<String, String> sorted = map == null ? Map.of() : new TreeMap<>(map);
        append(content, String.valueOf(sorted.size()));
        sorted.forEach((name, value) -> {
            append(content, name);
            append(content, value);
        });
    }

    private static void append(final StringBuilder content, final String value) {
        if (value == null) {
            content.append("-;");
        } else {
            content.append(value.length()).append(':').append(value).append(';');
        }
    }
}

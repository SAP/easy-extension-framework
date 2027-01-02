/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The tabs of the administration console for each role.
 */
@UnitTest
class EasyConsoleTabsTest {

    @Test
    void eachRoleOfTheConsole_hasBothPages() throws IOException {
        for (final String role : Set.of(EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER, EasyConsoleRoles.EASY_VIEWER)) {
            assertEquals(Set.of("/easyhac/extensions/", "/easyhac/repositories/"), pathsFor(role), role);
        }
        assertEquals(Set.of(), pathsFor("ROLE_HAC_MONITORING_MEMORY"));
    }

    private static Set<String> pathsFor(final String role) throws IOException {
        try (InputStream file = EasyConsoleTabsTest.class.getResourceAsStream("/easycore-tab-config.json")) {
            final JsonNode tab = new ObjectMapper().readTree(file).get(0);
            return StreamSupport.stream(tab.get("subTabs").spliterator(), false)
                    .filter(page -> StreamSupport.stream(page.get("roles").spliterator(), false).anyMatch(allowed -> role.equals(allowed.asText())))
                    .map(page -> tab.get("basePath").asText() + page.get("path").asText())
                    .collect(Collectors.toSet());
        }
    }
}

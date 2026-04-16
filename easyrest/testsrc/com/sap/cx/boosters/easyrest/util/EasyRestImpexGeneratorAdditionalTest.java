/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.util;

import com.sap.cx.boosters.easyrest.enums.HTTPMethods;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.util.impex.EasyRestImpexGenerator;
import de.hybris.bootstrap.annotations.UnitTest;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Additional unit tests for {@link EasyRestImpexGenerator}, focusing on edge cases and NPE fixes.
 */
@UnitTest
class EasyRestImpexGeneratorAdditionalTest {

    // ── Inputs that must produce an empty string ──────────────────────────────

    static Stream<Arguments> emptyResultCases() {
        final Collection<Object> empty = new ArrayList<>();

        final Collection<Object> nonEasyRest = new ArrayList<>();
        nonEasyRest.add("some string");
        nonEasyRest.add(42);

        return Stream.of(
                Arguments.of("empty collection",          empty),
                Arguments.of("non-EasyRest objects only", nonEasyRest)
        );
    }

    @ParameterizedTest(name = "[{index}] {0} → empty string")
    @MethodSource("emptyResultCases")
    void generateImpex_returnsEmptyString(final String label, final Collection<Object> data) {
        assertEquals(StringUtils.EMPTY, EasyRestImpexGenerator.generateImpex(data), label);
    }

    // ── Inputs that must not throw NPE and must contain expected content ───────

    static Stream<Arguments> npeGuardCases() {
        // EasyRestModel with no group set
        final EasyRestModel modelNoGroup = new EasyRestModel();
        modelNoGroup.setName("noGroupService");
        modelNoGroup.setPath("/nogroup");
        modelNoGroup.setMethod(HTTPMethods.GET);

        final Collection<Object> dataNoGroup = new ArrayList<>();
        dataNoGroup.add(modelNoGroup);

        // EasyRestGroup with null authorities and empty services
        final EasyRestGroupModel groupNullAuth = new EasyRestGroupModel();
        groupNullAuth.setName("EmptyGroup");
        groupNullAuth.setAllowedAuthorities(null);
        groupNullAuth.setEasyRestServices(Collections.emptyList());

        final Collection<Object> dataGroupNullAuth = new ArrayList<>();
        dataGroupNullAuth.add(groupNullAuth);

        return Stream.of(
                Arguments.of(
                        "EasyRestModel with null group",
                        dataNoGroup,
                        (Consumer<String>) result -> {
                            assertTrue(result.contains("noGroupService"),
                                    "Result should contain service name");
                            assertFalse(result.contains("UPDATE EasyRest; Name[unique=true]; easyRestGroup"),
                                    "Should not produce a rel entry for null group");
                        }
                ),
                Arguments.of(
                        "EasyRestGroup with null authorities",
                        dataGroupNullAuth,
                        (Consumer<String>) result -> {
                            assertTrue(result.contains("INSERT_UPDATE EasyRestGroup"),
                                    "Result should contain group header");
                            assertTrue(result.contains("EmptyGroup"),
                                    "Result should contain group name");
                        }
                )
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("npeGuardCases")
    void generateImpex_doesNotThrowNPE_andContainsExpectedContent(final String label,
            final Collection<Object> data,
            final Consumer<String> resultAssertions) {
        final String result = EasyRestImpexGenerator.generateImpex(data);
        assertNotNull(result, label + ": result must not be null");
        resultAssertions.accept(result);
    }

    // ── sanitize(): special characters are escaped correctly ──────────────────

    static Stream<Arguments> sanitizeCases() {
        // double quotes in path
        final EasyRestModel modelQuotes = new EasyRestModel();
        modelQuotes.setName("quotedPath");
        modelQuotes.setPath("/test/\"quoted\"");
        modelQuotes.setMethod(HTTPMethods.GET);

        final Collection<Object> dataQuotes = new ArrayList<>();
        dataQuotes.add(modelQuotes);

        // newline in script
        final EasyRestModel modelNewline = new EasyRestModel();
        modelNewline.setName("multilineScript");
        modelNewline.setPath("/multiline");
        modelNewline.setMethod(HTTPMethods.GET);
        modelNewline.setScript("line1\nline2");

        final Collection<Object> dataNewline = new ArrayList<>();
        dataNewline.add(modelNewline);

        return Stream.of(
                Arguments.of(
                        "double quotes in path are escaped and wrapped",
                        dataQuotes,
                        "\"/test/\"\"quoted\"\"\""
                ),
                Arguments.of(
                        "newline in script is wrapped in double-quotes",
                        dataNewline,
                        "\"line1\nline2\""
                )
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("sanitizeCases")
    void generateImpex_sanitizesSpecialCharacters(final String label,
            final Collection<Object> data,
            final String expectedSubstring) {
        final String result = EasyRestImpexGenerator.generateImpex(data);
        assertNotNull(result, label + ": result must not be null");
        assertTrue(result.contains(expectedSubstring), label);
    }

    // ── Full group-with-services: composite scenario ──────────────────────────

    @Test
    void generateImpex_groupWithServices_generatesRelImpex() {
        final EasyRestGroupModel group = new EasyRestGroupModel();
        group.setName("MyGroup");
        group.setAllowedAuthorities(Collections.emptySet());

        final EasyRestModel service = new EasyRestModel();
        service.setName("myService");
        service.setPath("/service");
        service.setMethod(HTTPMethods.GET);
        service.setEasyRestGroup(group);

        final List<EasyRestModel> services = new ArrayList<>();
        services.add(service);
        group.setEasyRestServices(services);

        final Collection<Object> data = new ArrayList<>();
        data.add(group);

        final String result = EasyRestImpexGenerator.generateImpex(data);

        assertNotNull(result);
        assertTrue(result.contains("INSERT_UPDATE EasyRestGroup"), "Should contain group header");
        assertTrue(result.contains("INSERT_UPDATE EasyRest"),      "Should contain REST header");
        assertTrue(result.contains("UPDATE EasyRest"),             "Should contain rel header");
        assertTrue(result.contains("MyGroup"),                     "Should contain group reference");
        assertTrue(result.contains("myService"),                   "Should contain service name");
    }
}

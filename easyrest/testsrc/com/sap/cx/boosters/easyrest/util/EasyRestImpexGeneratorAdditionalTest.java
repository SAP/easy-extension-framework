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
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Additional unit tests for {@link EasyRestImpexGenerator}, focusing on edge cases and NPE fixes.
 */
@UnitTest
public class EasyRestImpexGeneratorAdditionalTest {

    // ── Empty input ──────────────────────────────────────────────────────────

    @Test
    public void generateImpex_withEmptyCollection_returnsEmptyString() {
        String result = EasyRestImpexGenerator.generateImpex(new ArrayList<>());
        assertEquals(StringUtils.EMPTY, result);
    }

    @Test
    public void generateImpex_withNonEasyRestObjects_returnsEmptyString() {
        Collection<Object> data = new ArrayList<>();
        data.add("some string");
        data.add(42);
        String result = EasyRestImpexGenerator.generateImpex(data);
        assertEquals(StringUtils.EMPTY, result);
    }

    // ── NPE fix: easyRest with null easyRestGroup ────────────────────────────

    @Test
    public void generateImpex_easyRestWithNullGroup_doesNotThrowNPE() {
        EasyRestModel model = new EasyRestModel();
        model.setName("noGroupService");
        model.setPath("/nogroup");
        model.setMethod(HTTPMethods.GET);
        // easyRestGroup is intentionally not set (null)

        Collection<Object> data = new ArrayList<>();
        data.add(model);

        // Should not throw NPE
        String result = EasyRestImpexGenerator.generateImpex(data);
        assertNotNull(result);
        assertTrue("Result should contain service name", result.contains("noGroupService"));
        // The rel impex should be empty because there is no group
        assertFalse("Should not produce a rel entry for null group", result.contains("UPDATE EasyRest; Name[unique=true]; easyRestGroup"));
    }

    // ── EasyRestGroup with no allowed authorities ────────────────────────────

    @Test
    public void generateImpex_groupWithNullAuthorities_doesNotThrowNPE() {
        EasyRestGroupModel group = new EasyRestGroupModel();
        group.setName("EmptyGroup");
        group.setAllowedAuthorities(null);
        group.setEasyRestServices(Collections.emptyList());

        Collection<Object> data = new ArrayList<>();
        data.add(group);

        String result = EasyRestImpexGenerator.generateImpex(data);
        assertNotNull(result);
        assertTrue("Result should contain group header", result.contains("INSERT_UPDATE EasyRestGroup"));
        assertTrue("Result should contain group name", result.contains("EmptyGroup"));
    }

    // ── sanitize: value with double quotes ──────────────────────────────────

    @Test
    public void generateImpex_pathWithDoubleQuotes_escapesCorrectly() {
        EasyRestModel model = new EasyRestModel();
        model.setName("quotedPath");
        model.setPath("/test/\"quoted\"");
        model.setMethod(HTTPMethods.GET);

        Collection<Object> data = new ArrayList<>();
        data.add(model);

        String result = EasyRestImpexGenerator.generateImpex(data);
        assertNotNull(result);
        // The double quotes should be escaped and wrapped
        assertTrue("Path with quotes should be wrapped in double-quotes",
                result.contains("\"/test/\"\"quoted\"\"\""));
    }

    // ── sanitize: value with newline ─────────────────────────────────────────

    @Test
    public void generateImpex_scriptWithNewline_wrapsInDoubleQuotes() {
        EasyRestModel model = new EasyRestModel();
        model.setName("multilineScript");
        model.setPath("/multiline");
        model.setMethod(HTTPMethods.GET);
        model.setScript("line1\nline2");

        Collection<Object> data = new ArrayList<>();
        data.add(model);

        String result = EasyRestImpexGenerator.generateImpex(data);
        assertNotNull(result);
        // Script with newline should be wrapped in double-quotes
        assertTrue("Script with newline should be wrapped in double-quotes",
                result.contains("\"line1\nline2\""));
    }

    // ── EasyRestGroup with services ──────────────────────────────────────────

    @Test
    public void generateImpex_groupWithServices_generatesRelImpex() {
        EasyRestGroupModel group = new EasyRestGroupModel();
        group.setName("MyGroup");
        group.setAllowedAuthorities(Collections.emptySet());

        EasyRestModel service = new EasyRestModel();
        service.setName("myService");
        service.setPath("/service");
        service.setMethod(HTTPMethods.GET);
        service.setEasyRestGroup(group);

        List<EasyRestModel> services = new ArrayList<>();
        services.add(service);
        group.setEasyRestServices(services);

        Collection<Object> data = new ArrayList<>();
        data.add(group);

        String result = EasyRestImpexGenerator.generateImpex(data);
        assertNotNull(result);
        assertTrue("Should contain group header", result.contains("INSERT_UPDATE EasyRestGroup"));
        assertTrue("Should contain REST header", result.contains("INSERT_UPDATE EasyRest"));
        assertTrue("Should contain rel header", result.contains("UPDATE EasyRest"));
        assertTrue("Should contain group reference", result.contains("MyGroup"));
        assertTrue("Should contain service name", result.contains("myService"));
    }
}


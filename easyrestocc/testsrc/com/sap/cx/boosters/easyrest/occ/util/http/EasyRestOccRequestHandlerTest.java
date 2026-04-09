/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.util.http;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.configuration2.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyRestOccRequestHandler}.
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class EasyRestOccRequestHandlerTest {

    private EasyRestOccRequestHandler handler;

    @Mock
    private ConfigurationService configurationService;

    @Mock
    private Configuration configuration;

    private static final String OCC_WEB_ROOT = "/occ/v2";

    @Before
    public void setUp() {
        handler = new EasyRestOccRequestHandler();
        handler.setConfigurationService(configurationService);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getString("commercewebservices.webroot")).thenReturn(OCC_WEB_ROOT);
    }

    private void setUpRequest(String contextPath, String pathInfo, String servletPath) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath(contextPath);
        request.setPathInfo(pathInfo);
        request.setServletPath(servletPath);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    // ── OCC context path: use pathInfo ───────────────────────────────────────

    @Test
    public void getPath_occContext_withLeadingSlash_stripsSlash() {
        setUpRequest(OCC_WEB_ROOT, "/easy/myService", "/easy/myService");

        String path = handler.getPath();
        assertEquals("easy/myService", path);
    }

    @Test
    public void getPath_occContext_withoutLeadingSlash_returnsAsIs() {
        setUpRequest(OCC_WEB_ROOT, "easy/myService", "easy/myService");

        String path = handler.getPath();
        assertEquals("easy/myService", path);
    }

    @Test
    public void getPath_occContext_withNullPathInfo_fallsBackToServletPath() {
        setUpRequest(OCC_WEB_ROOT, null, "/easy/myService");
        // null pathInfo should fall back to super.getPath() which uses servletPath

        String path = handler.getPath();
        // super.getPath() strips leading slash from servletPath
        assertEquals("easy/myService", path);
    }

    @Test
    public void getPath_occContext_withEmptyPathInfo_stripsLeadingSlash() {
        setUpRequest(OCC_WEB_ROOT, "/", "/some/path");

        String path = handler.getPath();
        // "/" becomes "" after stripping
        assertEquals("", path);
    }

    // ── Non-OCC context path: falls back to super (servletPath) ─────────────

    @Test
    public void getPath_nonOccContext_fallsBackToServletPath() {
        setUpRequest("/acceleratorservices", "/easy/myService", "/easy/myService");

        String path = handler.getPath();
        // super.getPath() strips leading slash from servletPath
        assertEquals("easy/myService", path);
    }

    @Test
    public void getPath_nonOccContext_servletPathWithoutLeadingSlash() {
        setUpRequest("/acceleratorservices", null, "easy/myService");

        String path = handler.getPath();
        assertEquals("easy/myService", path);
    }
}


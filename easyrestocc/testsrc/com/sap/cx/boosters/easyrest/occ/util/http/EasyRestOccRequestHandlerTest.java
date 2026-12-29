/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.util.http;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EasyRestOccRequestHandler}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyRestOccRequestHandler Unit Tests")
class EasyRestOccRequestHandlerTest {

    private static final String OCC_WEB_ROOT = "/occ/v2";

    private EasyRestOccRequestHandler handler;

    @Mock private ConfigurationService configurationService;
    @Mock private Configuration configuration;

    @BeforeEach
    void setUp() {
        handler = new EasyRestOccRequestHandler();
        handler.setConfigurationService(configurationService);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getString("commercewebservices.webroot")).thenReturn(OCC_WEB_ROOT);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    // ── OCC context path ──────────────────────────────────────────────────────

    // The platform only runs a test class that has a test outside of the nested classes
    @Test
    @DisplayName("getPath() should keep a path of several parts")
    void getPath_severalParts() {
        setUpRequest(OCC_WEB_ROOT, "/easy/myService/part", "/easy/myService/part");
        assertEquals("easy/myService/part", handler.getPath());
    }

    @Nested
    @DisplayName("OCC context path (uses pathInfo)")
    class OccContext {

        @ParameterizedTest(name = "[{index}] pathInfo=''{1}'' → ''{2}''")
        @MethodSource("occPathScenarios")
        @DisplayName("getPath() should derive the path from pathInfo when context matches OCC web root")
        void getPath_occContext(String contextPath, String pathInfo, String servletPath, String expected) {
            setUpRequest(contextPath, pathInfo, servletPath);
            assertEquals(expected, handler.getPath());
        }

        static Stream<Arguments> occPathScenarios() {
            return Stream.of(
                    Arguments.of(OCC_WEB_ROOT, "/easy/myService", "/easy/myService", "easy/myService"),
                    Arguments.of(OCC_WEB_ROOT, "easy/myService",  "easy/myService",  "easy/myService"),
                    Arguments.of(OCC_WEB_ROOT, "/",               "/some/path",      ""),
                    Arguments.of(OCC_WEB_ROOT, null,              "/easy/myService", "easy/myService")
            );
        }
    }

    // ── Non-OCC context path ──────────────────────────────────────────────────

    @Nested
    @DisplayName("Non-OCC context path (falls back to super / servletPath)")
    class NonOccContext {

        @ParameterizedTest(name = "[{index}] servletPath=''{2}'' → ''{3}''")
        @MethodSource("nonOccPathScenarios")
        @DisplayName("getPath() should fall back to servletPath when context does not match OCC web root")
        void getPath_nonOccContext(String contextPath, String pathInfo, String servletPath, String expected) {
            setUpRequest(contextPath, pathInfo, servletPath);
            assertEquals(expected, handler.getPath());
        }

        static Stream<Arguments> nonOccPathScenarios() {
            return Stream.of(
                    Arguments.of("/acceleratorservices", "/easy/myService", "/easy/myService", "easy/myService"),
                    Arguments.of("/acceleratorservices", null,              "easy/myService",  "easy/myService")
            );
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private static void setUpRequest(String contextPath, String pathInfo, String servletPath) {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath(contextPath);
        request.setPathInfo(pathInfo);
        request.setServletPath(servletPath);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}

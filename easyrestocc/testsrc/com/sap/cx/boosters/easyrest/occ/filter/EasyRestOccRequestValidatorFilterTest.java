/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.filter;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.EasyRestCSRFTokenValidator;
import com.sap.cx.boosters.easyrest.service.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyRestOccRequestValidatorFilter}.
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class EasyRestOccRequestValidatorFilterTest {

    private EasyRestOccRequestValidatorFilter filter;

    @Mock
    private EasyRestService easyRestService;

    @Mock
    private EasyRestCSRFTokenValidator csrfTokenValidator;

    @Mock
    private EasyRestRequestHandler requestHandler;

    @Mock
    private EasyRestModel easyRestModel;

    @Mock
    private EasyRestPathMethod easyRestPathMethod;

    @Before
    public void setUp() {
        filter = new EasyRestOccRequestValidatorFilter();
        filter.setEasyRestService(easyRestService);
        filter.setCsrfTokenValidator(csrfTokenValidator);
        filter.setRequestHandler(requestHandler);
    }

    // ── doFilterInternal: null pathInfo does NOT throw NPE ───────────────────

    @Test
    public void doFilterInternal_withNullPathInfo_continuesFilterChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo(null); // simulate null pathInfo
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        // Chain should have been called (no early return)
        assertEquals(200, response.getStatus());
    }

    @Test
    public void doFilterInternal_withNonEasyPath_continuesFilterChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/products");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilterInternal(request, response, chain);

        // No validation triggered for non-easy paths
        verify(requestHandler, never()).findEasyRestByPath();
        assertEquals(200, response.getStatus());
    }

    // ── checkServiceFound: returns 404 when no matching service ──────────────

    @Test
    public void doFilterInternal_serviceNotFound_returns404() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(requestHandler.findEasyRestByPath()).thenReturn(Collections.emptyMap());
        when(requestHandler.getPath()).thenReturn("easy/myService");

        filter.doFilterInternal(request, response, chain);

        assertEquals(404, response.getStatus());
        assertEquals("Service not found", response.getContentAsString());
    }

    // ── checkServiceForMethodFound: returns 404 when method not matched ──────

    @Test
    public void doFilterInternal_invalidMethod_returns404() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(null); // null means method not matched

        filter.doFilterInternal(request, response, chain);

        assertEquals(404, response.getStatus());
        assertEquals("Invalid method", response.getContentAsString());
    }

    // ── checkValidCSRFToken: returns 403 when CSRF fails ─────────────────────

    @Test
    public void doFilterInternal_invalidCsrfToken_returns403() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.FALSE);
        when(easyRestModel.isCsrf()).thenReturn(true);

        filter.doFilterInternal(request, response, chain);

        assertEquals(403, response.getStatus());
        assertEquals("Invalid CSRF token", response.getContentAsString());
    }

    @Test
    public void doFilterInternal_validCsrfToken_continuesChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
        when(easyRestModel.isCsrf()).thenReturn(true);
        when(easyRestModel.isSsl()).thenReturn(false);
        when(requestHandler.getContentType()).thenReturn(null); // no content type → skip format check
        when(requestHandler.getMethod()).thenReturn("GET");
        when(requestHandler.getBody()).thenReturn(null);

        filter.doFilterInternal(request, response, chain);

        assertEquals(200, response.getStatus());
    }

    // ── checkSecure: returns 400 when SSL required but not secure ────────────

    @Test
    public void doFilterInternal_sslRequiredButNotSecure_returns400() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(); // isSecure() = false by default
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
        when(easyRestModel.isCsrf()).thenReturn(false);
        when(easyRestModel.isSsl()).thenReturn(true);

        filter.doFilterInternal(request, response, chain);

        assertEquals(400, response.getStatus());
        assertEquals("Should be secured", response.getContentAsString());
    }

    // ── checkValidRequestFormat: invalid content type ────────────────────────

    @Test
    public void doFilterInternal_invalidContentType_returns400() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
        when(easyRestModel.isCsrf()).thenReturn(false);
        when(easyRestModel.isSsl()).thenReturn(false);

        // POST with wrong content type for JSON endpoint
        when(requestHandler.getMethod()).thenReturn("POST");
        when(requestHandler.getContentType()).thenReturn("text/plain");
        when(requestHandler.getBody()).thenReturn("{\"key\":\"value\"}");

        com.sap.cx.boosters.easyrest.enums.RequestDataFormat jsonFormat =
                com.sap.cx.boosters.easyrest.enums.RequestDataFormat.JSON;
        when(easyRestModel.getFormat()).thenReturn(jsonFormat);

        filter.doFilterInternal(request, response, chain);

        assertEquals(400, response.getStatus());
        assertEquals("Invalid content type", response.getContentAsString());
    }

    // ── checkValidRequestFormat: valid JSON ──────────────────────────────────

    @Test
    public void doFilterInternal_validJsonBody_continuesChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
        when(easyRestModel.isCsrf()).thenReturn(false);
        when(easyRestModel.isSsl()).thenReturn(false);
        when(requestHandler.getMethod()).thenReturn("POST");
        when(requestHandler.getContentType()).thenReturn("application/json");
        when(requestHandler.getBody()).thenReturn("{\"key\":\"value\"}");
        when(easyRestModel.getFormat()).thenReturn(com.sap.cx.boosters.easyrest.enums.RequestDataFormat.JSON);
        // isValidJSON returns true for valid JSON
        when(easyRestService.isValidJSON("{\"key\":\"value\"}")).thenReturn(true);

        filter.doFilterInternal(request, response, chain);

        assertEquals(200, response.getStatus());
    }

    // ── checkValidRequestFormat: invalid JSON body ───────────────────────────

    @Test
    public void doFilterInternal_invalidJsonBody_returns400() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
        when(easyRestModel.isCsrf()).thenReturn(false);
        when(easyRestModel.isSsl()).thenReturn(false);
        when(requestHandler.getMethod()).thenReturn("POST");
        when(requestHandler.getContentType()).thenReturn("application/json");
        when(requestHandler.getBody()).thenReturn("{invalid-json}");
        when(easyRestModel.getFormat()).thenReturn(com.sap.cx.boosters.easyrest.enums.RequestDataFormat.JSON);
        // isValidJSON returns false for invalid JSON
        when(easyRestService.isValidJSON("{invalid-json}")).thenReturn(false);

        filter.doFilterInternal(request, response, chain);

        assertEquals(400, response.getStatus());
        assertEquals("Invalid JSON format", response.getContentAsString());
    }

    // ── GET request skips body/content-type checks ───────────────────────────

    @Test
    public void doFilterInternal_getRequest_skipsFormatCheck() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Map<EasyRestPathMethod, Map<String, String>> pathMap = new HashMap<>();
        pathMap.put(easyRestPathMethod, new HashMap<>());
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMap);
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
        when(easyRestModel.isCsrf()).thenReturn(false);
        when(easyRestModel.isSsl()).thenReturn(false);
        when(requestHandler.getMethod()).thenReturn("GET");
        when(requestHandler.getContentType()).thenReturn("application/json");
        when(requestHandler.getBody()).thenReturn(null);

        filter.doFilterInternal(request, response, chain);

        // GET should skip format validation
        verify(easyRestService, never()).isValidJSON(any());
        assertEquals(200, response.getStatus());
    }
}


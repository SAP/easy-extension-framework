/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.filter;

import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.EasyRestCSRFTokenValidator;
import com.sap.cx.boosters.easyrest.service.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyRestOccRequestValidatorFilter}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyRestOccRequestValidatorFilter Unit Tests")
class EasyRestOccRequestValidatorFilterTest {

    private EasyRestOccRequestValidatorFilter filter;

    @Mock private EasyRestService easyRestService;
    @Mock private EasyRestCSRFTokenValidator csrfTokenValidator;
    @Mock private EasyRestRequestHandler requestHandler;
    @Mock private EasyRestModel easyRestModel;
    @Mock private EasyRestPathMethod easyRestPathMethod;

    @BeforeEach
    void setUp() {
        filter = new EasyRestOccRequestValidatorFilter();
        filter.setEasyRestService(easyRestService);
        filter.setCsrfTokenValidator(csrfTokenValidator);
        filter.setRequestHandler(requestHandler);
    }

    // ── Path routing ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Path routing")
    class PathRouting {

        @Test
        @DisplayName("null pathInfo should pass through to filter chain without validation")
        void nullPathInfo_continuesFilterChain() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest();
            request.setPathInfo(null);
            final MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(200, response.getStatus());
            verifyNoInteractions(requestHandler);
        }

        @ParameterizedTest(name = "[{index}] pathInfo=''{0}'' → not an easy path, chain continues")
        @ValueSource(strings = {"/v2/products", "/v2/users/current", "/notEasy/service", "/v2/easysomething"})
        @DisplayName("non-easy paths should pass through without triggering validation")
        void nonEasyPath_continuesFilterChain(String pathInfo) throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest();
            request.setPathInfo(pathInfo);
            final MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilterInternal(request, response, new MockFilterChain());

            verify(requestHandler, never()).findEasyRestByPath();
            assertEquals(200, response.getStatus());
        }
    }

    // ── checkServiceFound ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("checkServiceFound")
    class CheckServiceFound {

        @Test
        @DisplayName("empty service map → 404 'Service not found'")
        void serviceNotFound_returns404() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            when(requestHandler.findEasyRestByPath()).thenReturn(Collections.emptyMap());
            when(requestHandler.getPath()).thenReturn("easy/myService");

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(404, response.getStatus());
            assertEquals("Service not found", response.getContentAsString());
        }
    }

    // ── checkServiceForMethodFound ────────────────────────────────────────────

    @Nested
    @DisplayName("checkServiceForMethodFound")
    class CheckServiceForMethodFound {

        @Test
        @DisplayName("getEasyRest() returns null → 404 'Invalid method'")
        void invalidMethod_returns404() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            when(requestHandler.findEasyRestByPath()).thenReturn(pathMapWithOneEntry());
            when(requestHandler.getEasyRest()).thenReturn(null);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(404, response.getStatus());
            assertEquals("Invalid method", response.getContentAsString());
        }
    }

    // ── checkValidCSRFToken ───────────────────────────────────────────────────

    @Nested
    @DisplayName("checkValidCSRFToken")
    class CheckValidCSRFToken {

        @Test
        @DisplayName("CSRF enabled + invalid token → 403 'Invalid CSRF token'")
        void invalidCsrfToken_returns403() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubServiceAndMethod();
            when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.FALSE);
            when(easyRestModel.isCsrf()).thenReturn(true);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(403, response.getStatus());
            assertEquals("Invalid CSRF token", response.getContentAsString());
        }

        @Test
        @DisplayName("CSRF enabled + valid token → continues chain")
        void validCsrfToken_continuesChain() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubServiceAndMethod();
            when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
            when(easyRestModel.isCsrf()).thenReturn(true);
            when(easyRestModel.isSsl()).thenReturn(false);
            when(requestHandler.getContentType()).thenReturn(null);
            when(requestHandler.getMethod()).thenReturn("GET");
            when(requestHandler.getBody()).thenReturn(null);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(200, response.getStatus());
        }

        @Test
        @DisplayName("CSRF disabled → skips CSRF check and continues chain")
        void csrfDisabled_continuesChain() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubServiceAndMethod();
            when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.FALSE);
            when(easyRestModel.isCsrf()).thenReturn(false);
            when(easyRestModel.isSsl()).thenReturn(false);
            when(requestHandler.getContentType()).thenReturn(null);
            when(requestHandler.getMethod()).thenReturn("GET");
            when(requestHandler.getBody()).thenReturn(null);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(200, response.getStatus());
        }
    }

    // ── checkSecure ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("checkSecure")
    class CheckSecure {

        @Test
        @DisplayName("SSL required but request is not secure → 400 'Should be secured'")
        void sslRequiredButNotSecure_returns400() throws Exception {
            final MockHttpServletRequest request = easyRequest(); // isSecure() = false by default
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubServiceAndMethod();
            when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
            when(easyRestModel.isCsrf()).thenReturn(false);
            when(easyRestModel.isSsl()).thenReturn(true);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(400, response.getStatus());
            assertEquals("Should be secured", response.getContentAsString());
        }

        @Test
        @DisplayName("SSL required and request is secure → continues chain")
        void sslRequiredAndSecure_continuesChain() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            request.setSecure(true);
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubServiceAndMethod();
            when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
            when(easyRestModel.isCsrf()).thenReturn(false);
            when(easyRestModel.isSsl()).thenReturn(true);
            when(requestHandler.getContentType()).thenReturn(null);
            when(requestHandler.getMethod()).thenReturn("GET");
            when(requestHandler.getBody()).thenReturn(null);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(200, response.getStatus());
        }
    }

    // ── checkValidRequestFormat ───────────────────────────────────────────────

    @Nested
    @DisplayName("checkValidRequestFormat")
    class CheckValidRequestFormat {

        @ParameterizedTest(name = "[{index}] method={0} → body/content-type check skipped")
        @ValueSource(strings = {"GET", "DELETE", "HEAD", "OPTIONS"})
        @DisplayName("read-only HTTP methods should skip format validation")
        void readOnlyMethods_skipFormatCheck(String method) throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubPassthroughToFormatCheck(request, response);
            when(requestHandler.getMethod()).thenReturn(method);
            when(requestHandler.getContentType()).thenReturn("application/json");
            when(requestHandler.getBody()).thenReturn(null);

            filter.doFilterInternal(request, response, new MockFilterChain());

            verify(easyRestService, never()).isValidJSON(any());
            assertEquals(200, response.getStatus());
        }

        @Test
        @DisplayName("POST with wrong content type for JSON endpoint → 400 'Invalid content type'")
        void invalidContentType_returns400() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubPassthroughToFormatCheck(request, response);
            when(requestHandler.getMethod()).thenReturn("POST");
            when(requestHandler.getContentType()).thenReturn("text/plain");
            when(requestHandler.getBody()).thenReturn("{\"key\":\"value\"}");
            when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.JSON);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(400, response.getStatus());
            assertEquals("Invalid content type", response.getContentAsString());
        }

        @ParameterizedTest(name = "[{index}] method={0} with valid JSON → 200")
        @ValueSource(strings = {"POST", "PUT", "PATCH"})
        @DisplayName("write methods with valid JSON body → continues chain")
        void validJsonBody_continuesChain(String method) throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubPassthroughToFormatCheck(request, response);
            when(requestHandler.getMethod()).thenReturn(method);
            when(requestHandler.getContentType()).thenReturn("application/json");
            when(requestHandler.getBody()).thenReturn("{\"key\":\"value\"}");
            when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.JSON);
            when(easyRestService.isValidJSON("{\"key\":\"value\"}")).thenReturn(true);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(200, response.getStatus());
        }

        @ParameterizedTest(name = "[{index}] method={0} with invalid JSON → 400")
        @ValueSource(strings = {"POST", "PUT", "PATCH"})
        @DisplayName("write methods with malformed JSON body → 400 'Invalid JSON format'")
        void invalidJsonBody_returns400(String method) throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubPassthroughToFormatCheck(request, response);
            when(requestHandler.getMethod()).thenReturn(method);
            when(requestHandler.getContentType()).thenReturn("application/json");
            when(requestHandler.getBody()).thenReturn("{invalid-json}");
            when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.JSON);
            when(easyRestService.isValidJSON("{invalid-json}")).thenReturn(false);

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertEquals(400, response.getStatus());
            assertEquals("Invalid JSON format", response.getContentAsString());
        }

        @Test
        @DisplayName("null content type → skips all format validation and continues chain")
        void nullContentType_skipsFormatCheck() throws Exception {
            final MockHttpServletRequest request = easyRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubPassthroughToFormatCheck(request, response);
            when(requestHandler.getMethod()).thenReturn("POST");
            when(requestHandler.getContentType()).thenReturn(null);
            when(requestHandler.getBody()).thenReturn(null);

            filter.doFilterInternal(request, response, new MockFilterChain());

            verify(easyRestService, never()).isValidJSON(any());
            assertEquals(200, response.getStatus());
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Returns a request whose pathInfo matches the easy-path regex. */
    private static MockHttpServletRequest easyRequest() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.setPathInfo("/v2/easy/myService");
        return request;
    }

    /** Stubs requestHandler to return a non-empty path map and a non-null EasyRestModel. */
    private void stubServiceAndMethod() {
        when(requestHandler.findEasyRestByPath()).thenReturn(pathMapWithOneEntry());
        when(requestHandler.getEasyRest()).thenReturn(easyRestModel);
    }

    /**
     * Stubs all checks up to (and including) the CSRF/SSL gates so the test
     * lands directly in {@code checkValidRequestFormat}.
     */
    private void stubPassthroughToFormatCheck(MockHttpServletRequest request,
                                              MockHttpServletResponse response) {
        stubServiceAndMethod();
        when(csrfTokenValidator.validate(request, response)).thenReturn(Boolean.TRUE);
        when(easyRestModel.isCsrf()).thenReturn(false);
        when(easyRestModel.isSsl()).thenReturn(false);
    }

    private Map<EasyRestPathMethod, Map<String, String>> pathMapWithOneEntry() {
        final Map<EasyRestPathMethod, Map<String, String>> map = new HashMap<>();
        map.put(easyRestPathMethod, new HashMap<>());
        return map;
    }
}


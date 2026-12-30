/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.interceptors;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.enums.ResponseContentType;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import com.sap.cx.boosters.easyrest.util.http.EasyRestResponseHandler;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserGroupModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyRestInterceptor}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyRestInterceptor Unit Tests")
class EasyRestInterceptorTest {

    private EasyRestInterceptor interceptor;

    @Mock private EasyRestService easyRestService;
    @Mock private EasyRestRequestHandler easyRestRequestHandler;
    @Mock private EasyRestResponseHandler easyRestResponseHandler;
    @Mock private EasyRestModel easyRestModel;

    @BeforeEach
    void setUp() {
        interceptor = new EasyRestInterceptor();
        interceptor.setEasyRestService(easyRestService);
        interceptor.setEasyRestRequestHandler(easyRestRequestHandler);
        interceptor.setEasyRestResponseHandler(easyRestResponseHandler);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ── Path routing ──────────────────────────────────────────────────────────

    // The platform only runs a test class that has a test outside of the nested classes
    @Test
    @DisplayName("null easyRest → returns false and responds 404")
    void nullEasyRest_returns404() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        when(easyRestRequestHandler.getEasyRest()).thenReturn(null);

        final boolean result = interceptor.preHandle(request, response, new Object());

        assertFalse(result, "Should stop processing when easyRest is null");
        assertEquals(404, response.getStatus());
    }

    @Nested
    @DisplayName("Path routing")
    class PathRouting {

        @ParameterizedTest(name = "[{index}] URI=''{0}'' → not an easy URI, passes through")
        @ValueSource(strings = {"/v2/products", "/v2/users/current", "/api/services", "/v2/easysomething"})
        @DisplayName("non-easy URIs should return true without executing any service")
        void nonEasyUri_returnsTrueWithoutExecution(String uri) throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
            final MockHttpServletResponse response = new MockHttpServletResponse();

            final boolean result = interceptor.preHandle(request, response, new Object());

            assertTrue(result, "Non-easy URI should pass through");
            verify(easyRestRequestHandler, never()).getEasyRest();
        }
    }

    // ── Null easyRest (defensive) ─────────────────────────────────────────────

    @Nested
    @DisplayName("Null easyRest guard")
    class NullEasyRestGuard {

    }

    // ── Execution routing ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("Execution routing")
    class ExecutionRouting {

        @Test
        @DisplayName("non-empty springBean → executes via Spring and returns false")
        void withSpringBean_executesViaSpring() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubRequestHandler(null);
            when(easyRestModel.getSpringBean()).thenReturn("mySpringBean");

            final EasyRestResponse easyRestResponse = easyResponse("hello");
            when(easyRestService.executeBySpring(eq("mySpringBean"), any(EasyRestContext.class)))
                    .thenReturn(easyRestResponse);
            when(easyRestResponseHandler.getResponse(eq(easyRestModel), eq(easyRestResponse)))
                    .thenReturn(ResponseEntity.ok("hello"));

            final boolean result = interceptor.preHandle(request, response, new Object());

            assertFalse(result, "Should stop further handling after easy execution");
            verify(easyRestService).executeBySpring(eq("mySpringBean"), any(EasyRestContext.class));
        }
    }

    // ── Answer ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Answer in the content type of the service")
    class Answer {

        private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
        private final MockHttpServletResponse response = new MockHttpServletResponse();

        @BeforeEach
        void setUp() {
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
            interceptor.setEasyRestResponseHandler(new EasyRestResponseHandler());
        }

        @AfterEach
        void tearDown() {
            RequestContextHolder.resetRequestAttributes();
        }

        @Test
        @DisplayName("a text is written as it is if the service does not answer with JSON")
        void text_isNotQuoted() throws Exception {
            answer(ResponseContentType.TEXT, "text/plain", Map.of("responseCode", 200, "body", "0123 \"\u00e4\""));

            assertEquals("0123 \"\u00e4\"", response.getContentAsString(StandardCharsets.UTF_8));
            assertTrue(response.getContentType().startsWith("text/plain"), response.getContentType());
        }

        @Test
        @DisplayName("a text of a JSON service stays a JSON text")
        void textOfAJsonService_isQuoted() throws Exception {
            answer(ResponseContentType.JSON, "application/json", Map.of("responseCode", 200, "body", "hello"));

            assertEquals("\"hello\"", response.getContentAsString());
        }

        @Test
        @DisplayName("an object is JSON, whatever the content type")
        void objectOfATextService_isJson() throws Exception {
            answer(ResponseContentType.TEXT, "text/plain", Map.of("responseCode", 201, "body", Map.of("a", 1)));

            assertEquals("{\"a\":1}", response.getContentAsString());
            assertEquals(201, response.getStatus());
        }

        @Test
        @DisplayName("a stream is written and closed")
        void stream_isWritten() throws Exception {
            final boolean[] closed = new boolean[1];
            final InputStream stream = new ByteArrayInputStream(new byte[]{0, 1, (byte) 200}) {
                @Override
                public void close() {
                    closed[0] = true;
                }
            };

            answer(ResponseContentType.STREAM, "application/octet-stream", Map.of("responseCode", 200, "stream", stream));

            assertArrayEquals(new byte[]{0, 1, (byte) 200}, response.getContentAsByteArray());
            assertEquals("application/octet-stream", response.getContentType());
            assertTrue(closed[0]);
        }

        private void answer(final ResponseContentType type, final String text, final Map<String, Object> answer) throws Exception {
            stubRequestHandler(null);
            when(easyRestModel.getSpringBean()).thenReturn("myBean");
            lenient().when(easyRestModel.getContentType()).thenReturn(type);
            when(easyRestModel.getContentTypeText()).thenReturn(text);
            when(easyRestModel.getCacheControlConfiguration()).thenReturn("no-store");
            final EasyRestResponse easyRestResponse = new EasyRestResponse();
            easyRestResponse.setResponseCode((Integer) answer.get("responseCode"));
            easyRestResponse.setBody(answer.get("body"));
            easyRestResponse.setStream((InputStream) answer.get("stream"));
            when(easyRestService.executeBySpring(eq("myBean"), any(EasyRestContext.class))).thenReturn(easyRestResponse);

            assertFalse(interceptor.preHandle(request, response, new Object()));
        }
    }

    // ── Context building ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("EasyRestContext building")
    class ContextBuilding {

        @Test
        @DisplayName("parameter with empty values array should be skipped (no ArrayIndexOutOfBoundsException)")
        void parametersWithEmptyValuesArray_skippedWithoutException() {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            final Map<String, String[]> params = new HashMap<>();
            params.put("emptyParam", new String[0]);   // was ArrayIndexOutOfBoundsException
            params.put("validParam", new String[]{"value"});

            when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
            when(easyRestModel.getAuthenticationMethod()).thenReturn(AuthenticationMethod.NONE);
            when(easyRestModel.getEasyRestGroup()).thenReturn(null);
            when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
            when(easyRestRequestHandler.getParameters()).thenReturn(params);
            when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
            when(easyRestRequestHandler.getBody()).thenReturn(null);
            when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
            when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());
            when(easyRestModel.getSpringBean()).thenReturn("myBean");

            final ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
            when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture()))
                    .thenReturn(easyResponse(""));
            when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(ResponseEntity.ok(Map.of()));

            assertDoesNotThrow(() -> interceptor.preHandle(request, response, new Object()));

            final EasyRestContext ctx = ctxCaptor.getValue();
            assertNotNull(ctx.getParameters());
            assertNull(ctx.getParameters().get("emptyParam"),
                    "Empty-array param should not be present in context");
            assertEquals("value", ctx.getParameters().get("validParam"));
        }

        @Test
        @DisplayName("JSON body should be parsed into a Map in context")
        void jsonBody_isParsedIntoContext() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubRequestHandler("{\"key\":\"value\"}");
            when(easyRestModel.getSpringBean()).thenReturn("myBean");
            when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.JSON);

            final ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
            when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture()))
                    .thenReturn(easyResponse(""));
            when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(ResponseEntity.ok(Map.of()));

            interceptor.preHandle(request, response, new Object());

            final EasyRestContext ctx = ctxCaptor.getValue();
            assertNotNull(ctx.getBody(), "JSON body should be parsed into context");
            assertInstanceOf(Map.class, ctx.getBody(),
                    "Groovy JsonSlurper returns a Map for JSON objects");
        }

        @Test
        @DisplayName("XML body should be stored as a plain String in context")
        void xmlBody_isSetAsStringInContext() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubRequestHandler("<root><item>1</item></root>");
            when(easyRestModel.getSpringBean()).thenReturn("myBean");
            when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.XML);

            final ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
            when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture()))
                    .thenReturn(easyResponse(""));
            when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(ResponseEntity.ok(Map.of()));

            interceptor.preHandle(request, response, new Object());

            final EasyRestContext ctx = ctxCaptor.getValue();
            assertNotNull(ctx.getBody(), "XML body should be set as string in context");
            assertEquals("<root><item>1</item></root>", ctx.getBody());
        }

        @Test
        @DisplayName("null body should remain null in context")
        void nullBody_remainsNullInContext() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            stubRequestHandler(null);
            when(easyRestModel.getSpringBean()).thenReturn("myBean");

            final ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
            when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture()))
                    .thenReturn(easyResponse(""));
            when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(ResponseEntity.ok(Map.of()));

            interceptor.preHandle(request, response, new Object());

            assertNull(ctxCaptor.getValue().getBody(), "Null body should remain null in context");
        }
    }

    // ── Authorization check ───────────────────────────────────────────────────

    @Nested
    @DisplayName("Authorization check")
    class AuthorizationCheck {

        @Mock private EasyRestGroupModel group;

        @Test
        @DisplayName("no authenticated principal → returns false and responds 401")
        void unauthenticated_returns401() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
            when(easyRestModel.getAuthenticationMethod()).thenReturn(AuthenticationMethod.OAUTH);
            // SecurityContext has no authentication (default after clearContext)

            final boolean result = interceptor.preHandle(request, response, new Object());

            assertFalse(result);
            assertEquals(401, response.getStatus());
            verify(easyRestService, never()).executeBySpring(any(), any());
        }

        @Test
        @DisplayName("caller without a token, whom OCC takes for the user anonymous → returns false and responds 401")
        void anonymous_returns401() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
            when(easyRestModel.getAuthenticationMethod()).thenReturn(AuthenticationMethod.OAUTH);
            SecurityContextHolder.getContext().setAuthentication(
                    new AnonymousAuthenticationToken("key", "anonymous", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

            final boolean result = interceptor.preHandle(request, response, new Object());

            assertFalse(result);
            assertEquals(401, response.getStatus());
            verify(easyRestService, never()).executeBySpring(any(), any());
        }

        @Test
        @DisplayName("authenticated but not in allowed group → returns false and responds 403")
        void authenticatedWrongGroup_returns403() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            final UserGroupModel allowedGroup = mock(UserGroupModel.class);
            when(allowedGroup.getUid()).thenReturn("admingroup");

            when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
            when(easyRestModel.getAuthenticationMethod()).thenReturn(AuthenticationMethod.OAUTH);
            when(easyRestModel.getEasyRestGroup()).thenReturn(group);
            when(group.getAllowedAuthorities()).thenReturn(Set.of(allowedGroup));

            // authenticated as a user that only holds ROLE_CUSTOMERGROUP
            final var auth = new TestingAuthenticationToken("user", "creds", "ROLE_CUSTOMERGROUP");
            SecurityContextHolder.getContext().setAuthentication(auth);

            final boolean result = interceptor.preHandle(request, response, new Object());

            assertFalse(result);
            assertEquals(403, response.getStatus());
            verify(easyRestService, never()).executeBySpring(any(), any());
        }

        @Test
        @DisplayName("authenticated with correct group → executes service and returns false")
        void authenticatedCorrectGroup_executesService() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            final UserGroupModel allowedGroup = mock(UserGroupModel.class);
            when(allowedGroup.getUid()).thenReturn("admingroup");

            when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
            when(easyRestModel.getAuthenticationMethod()).thenReturn(AuthenticationMethod.OAUTH);
            when(easyRestModel.getEasyRestGroup()).thenReturn(group);
            when(group.getAllowedAuthorities()).thenReturn(Set.of(allowedGroup));
            when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
            when(easyRestRequestHandler.getParameters()).thenReturn(Collections.emptyMap());
            when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
            when(easyRestRequestHandler.getBody()).thenReturn(null);
            when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
            when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());
            when(easyRestModel.getSpringBean()).thenReturn("myBean");

            // authenticated as a user that holds the matching role
            final var auth = new TestingAuthenticationToken("admin", "creds", "ROLE_ADMINGROUP");
            SecurityContextHolder.getContext().setAuthentication(auth);

            when(easyRestService.executeBySpring(eq("myBean"), any(EasyRestContext.class)))
                    .thenReturn(easyResponse("ok"));
            when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(ResponseEntity.ok(Map.of()));

            final boolean result = interceptor.preHandle(request, response, new Object());

            assertFalse(result);
            assertNotEquals(401, response.getStatus());
            assertNotEquals(403, response.getStatus());
            verify(easyRestService).executeBySpring(eq("myBean"), any(EasyRestContext.class));
        }

        @Test
        @DisplayName("NONE auth method with allowedAuthorities defined → returns false and responds 403 (misconfiguration)")
        void noneAuthMethodWithAllowedAuthorities_returns403() throws Exception {
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            final UserGroupModel allowedGroup = mock(UserGroupModel.class);

            when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
            when(easyRestModel.getAuthenticationMethod()).thenReturn(AuthenticationMethod.NONE);
            when(easyRestModel.getEasyRestGroup()).thenReturn(group);
            when(group.getAllowedAuthorities()).thenReturn(Set.of(allowedGroup));

            final boolean result = interceptor.preHandle(request, response, new Object());

            assertFalse(result);
            assertEquals(403, response.getStatus());
            verify(easyRestService, never()).executeBySpring(any(), any());
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Stubs the request handler with standard values and the given {@code body}. */
    private void stubRequestHandler(String body) {
        when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(easyRestModel.getAuthenticationMethod()).thenReturn(AuthenticationMethod.NONE);
        when(easyRestModel.getEasyRestGroup()).thenReturn(null);
        when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
        when(easyRestRequestHandler.getParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getBody()).thenReturn(body);
        when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());
    }

    /** Builds a minimal {@link EasyRestResponse} with HTTP 200 and the given {@code body}. */
    private static EasyRestResponse easyResponse(String body) {
        final EasyRestResponse r = new EasyRestResponse();
        r.setResponseCode(200);
        r.setBody(body);
        return r;
    }
}


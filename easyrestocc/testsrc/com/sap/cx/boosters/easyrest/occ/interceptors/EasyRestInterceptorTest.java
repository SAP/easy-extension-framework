/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.occ.interceptors;

import com.sap.cx.boosters.easyrest.EasyRestContext;
import com.sap.cx.boosters.easyrest.EasyRestResponse;
import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import com.sap.cx.boosters.easyrest.util.http.EasyRestResponseHandler;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyRestInterceptor}.
 */
@UnitTest
@RunWith(MockitoJUnitRunner.class)
public class EasyRestInterceptorTest {

    private EasyRestInterceptor interceptor;

    @Mock
    private EasyRestService easyRestService;

    @Mock
    private EasyRestRequestHandler easyRestRequestHandler;

    @Mock
    private EasyRestResponseHandler easyRestResponseHandler;

    @Mock
    private EasyRestModel easyRestModel;

    @Before
    public void setUp() {
        interceptor = new EasyRestInterceptor();
        interceptor.setEasyRestService(easyRestService);
        interceptor.setEasyRestRequestHandler(easyRestRequestHandler);
        interceptor.setEasyRestResponseHandler(easyRestResponseHandler);
    }

    // ── Non-easy URI passes through ──────────────────────────────────────────

    @Test
    public void preHandle_nonEasyUri_returnsTrueWithoutExecution() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/products");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean result = interceptor.preHandle(request, response, new Object());

        assertTrue("Non-easy URI should pass through", result);
        verify(easyRestRequestHandler, never()).getEasyRest();
    }

    // ── Null easyrest (defensive) ─────────────────────────────────────────────

    @Test
    public void preHandle_easyUri_nullEasyRest_returns404() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(easyRestRequestHandler.getEasyRest()).thenReturn(null);

        boolean result = interceptor.preHandle(request, response, new Object());

        assertFalse("Should stop processing when easyrest is null", result);
        assertEquals(404, response.getStatus());
    }

    // ── Spring bean execution path ────────────────────────────────────────────

    @Test
    public void preHandle_withSpringBean_executesViaSpring() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
        when(easyRestRequestHandler.getParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getBody()).thenReturn(null);
        when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());

        when(easyRestModel.getSpringBean()).thenReturn("mySpringBean");

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode(200);
        easyRestResponse.setBody("hello");
        when(easyRestService.executeBySpring(eq("mySpringBean"), any(EasyRestContext.class)))
                .thenReturn(easyRestResponse);
        when(easyRestResponseHandler.getResponse(eq(easyRestModel), eq(easyRestResponse)))
                .thenReturn(Map.of("body", "hello", "responseCode", 200));

        boolean result = interceptor.preHandle(request, response, new Object());

        assertFalse("Should stop further handling after easy execution", result);
        verify(easyRestService).executeBySpring(eq("mySpringBean"), any(EasyRestContext.class));
        verify(easyRestService, never()).executeByScript(any(), any());
    }

    // ── Script execution path ─────────────────────────────────────────────────

    @Test
    public void preHandle_withScript_executesViaScript() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
        when(easyRestRequestHandler.getParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getBody()).thenReturn("{\"name\":\"test\"}");
        when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());

        when(easyRestModel.getSpringBean()).thenReturn(""); // empty → script path
        when(easyRestModel.getScript()).thenReturn("return ['body':'OK']");
        when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.JSON);

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode(200);
        easyRestResponse.setBody("OK");
        when(easyRestService.executeByScript(eq("return ['body':'OK']"), any(EasyRestContext.class)))
                .thenReturn(easyRestResponse);
        when(easyRestResponseHandler.getResponse(eq(easyRestModel), eq(easyRestResponse)))
                .thenReturn(Map.of("body", "OK", "responseCode", 200));

        boolean result = interceptor.preHandle(request, response, new Object());

        assertFalse(result);
        verify(easyRestService).executeByScript(eq("return ['body':'OK']"), any(EasyRestContext.class));
        verify(easyRestService, never()).executeBySpring(any(), any());
    }

    // ── buildContext: parameters with empty values array ─────────────────────

    @Test
    public void preHandle_parametersWithEmptyValuesArray_doesNotThrowArrayIndexOutOfBounds() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Map<String, String[]> params = new HashMap<>();
        params.put("emptyParam", new String[0]);  // empty array — was ArrayIndexOutOfBoundsException
        params.put("validParam", new String[]{"value"});

        when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
        when(easyRestRequestHandler.getParameters()).thenReturn(params);
        when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getBody()).thenReturn(null);
        when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());
        when(easyRestModel.getSpringBean()).thenReturn("myBean");

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode(200);
        easyRestResponse.setBody("");
        ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
        when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture())).thenReturn(easyRestResponse);
        when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(Map.of());

        // Should NOT throw ArrayIndexOutOfBoundsException
        interceptor.preHandle(request, response, new Object());

        EasyRestContext capturedCtx = ctxCaptor.getValue();
        assertNotNull(capturedCtx.getParameters());
        // emptyParam should NOT be in context (empty values array skipped), validParam should be
        assertNull("Empty array param should not be in context", capturedCtx.getParameters().get("emptyParam"));
        assertEquals("value", capturedCtx.getParameters().get("validParam"));
    }

    // ── buildContext: JSON body is parsed ─────────────────────────────────────

    @Test
    public void preHandle_jsonBody_isParsedIntoContext() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
        when(easyRestRequestHandler.getParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getBody()).thenReturn("{\"key\":\"value\"}");
        when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());
        when(easyRestModel.getSpringBean()).thenReturn("myBean");
        when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.JSON);

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode(200);
        easyRestResponse.setBody("");
        ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
        when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture())).thenReturn(easyRestResponse);
        when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(Map.of());

        interceptor.preHandle(request, response, new Object());

        EasyRestContext capturedCtx = ctxCaptor.getValue();
        assertNotNull("JSON body should be parsed into context", capturedCtx.getBody());
        // Groovy JsonSlurper returns a Map for JSON objects
        assertTrue(capturedCtx.getBody() instanceof Map);
    }

    // ── buildContext: non-JSON body is set as String ──────────────────────────

    @Test
    public void preHandle_xmlBody_isSetAsStringInContext() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
        when(easyRestRequestHandler.getParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getBody()).thenReturn("<root><item>1</item></root>");
        when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());
        when(easyRestModel.getSpringBean()).thenReturn("myBean");
        when(easyRestModel.getFormat()).thenReturn(RequestDataFormat.XML);

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode(200);
        easyRestResponse.setBody("");
        ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
        when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture())).thenReturn(easyRestResponse);
        when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(Map.of());

        interceptor.preHandle(request, response, new Object());

        EasyRestContext capturedCtx = ctxCaptor.getValue();
        assertNotNull("XML body should be set as string in context", capturedCtx.getBody());
        assertEquals("<root><item>1</item></root>", capturedCtx.getBody());
    }

    // ── buildContext: null body stays null ────────────────────────────────────

    @Test
    public void preHandle_nullBody_remainsNullInContext() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v2/easy/myService");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(easyRestRequestHandler.getEasyRest()).thenReturn(easyRestModel);
        when(easyRestRequestHandler.getPath()).thenReturn("easy/myService");
        when(easyRestRequestHandler.getParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getPathParameters()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getBody()).thenReturn(null);
        when(easyRestRequestHandler.getHeaders()).thenReturn(Collections.emptyMap());
        when(easyRestRequestHandler.getParts()).thenReturn(Collections.emptyList());
        when(easyRestModel.getSpringBean()).thenReturn("myBean");

        EasyRestResponse easyRestResponse = new EasyRestResponse();
        easyRestResponse.setResponseCode(200);
        easyRestResponse.setBody("");
        ArgumentCaptor<EasyRestContext> ctxCaptor = ArgumentCaptor.forClass(EasyRestContext.class);
        when(easyRestService.executeBySpring(eq("myBean"), ctxCaptor.capture())).thenReturn(easyRestResponse);
        when(easyRestResponseHandler.getResponse(any(), any())).thenReturn(Map.of());

        interceptor.preHandle(request, response, new Object());

        EasyRestContext capturedCtx = ctxCaptor.getValue();
        assertNull("Null body should remain null in context", capturedCtx.getBody());
    }
}


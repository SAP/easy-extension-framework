/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.web.authentication;

import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.servicelayer.session.SessionService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.AuthenticationException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyBackofficeAuthenticationFailureHandler}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyBackofficeAuthenticationFailureHandler Unit Tests")
class EasyBackofficeAuthenticationFailureHandlerTest {

    @InjectMocks
    private EasyBackofficeAuthenticationFailureHandler handler;

    @Mock
    private SessionService sessionService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private AuthenticationException authenticationException;

    @BeforeEach
    void setUp() {
        lenient().when(request.getSession()).thenReturn(mock(HttpSession.class));
        lenient().when(request.getCookies()).thenReturn(new Cookie[0]);
        lenient().when(request.getContextPath()).thenReturn("/backoffice");
        lenient().when(response.encodeRedirectURL(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    // -----------------------------------------------------------------------
    // JWT clearing cookie
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("onAuthenticationFailure() should add a JWT clearing cookie with maxAge=0")
    void testOnAuthenticationFailure_addsClearingCookieWithMaxAgeZero() throws Exception {
        // when
        handler.onAuthenticationFailure(request, response, authenticationException);

        // then
        final ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        final Cookie cookie = cookieCaptor.getValue();
        assertEquals("jwtToken-backoffice", cookie.getName(), "Cookie name must be 'jwtToken-backoffice'");
        assertEquals(0, cookie.getMaxAge(), "maxAge must be 0 to delete the cookie");
    }

    @Test
    @DisplayName("onAuthenticationFailure() should add a JWT clearing cookie with path='/'")
    void testOnAuthenticationFailure_addsClearingCookieWithRootPath() throws Exception {
        // when
        handler.onAuthenticationFailure(request, response, authenticationException);

        // then
        final ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        assertEquals("/", cookieCaptor.getValue().getPath());
    }

    @Test
    @DisplayName("onAuthenticationFailure() should add a JWT clearing cookie with httpOnly=true")
    void testOnAuthenticationFailure_addsClearingCookieWithHttpOnly() throws Exception {
        // when
        handler.onAuthenticationFailure(request, response, authenticationException);

        // then
        final ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        assertTrue(cookieCaptor.getValue().isHttpOnly(), "Cookie must be HttpOnly");
    }

    @Test
    @DisplayName("onAuthenticationFailure() should add a JWT clearing cookie with secure=true")
    void testOnAuthenticationFailure_addsClearingCookieWithSecure() throws Exception {
        // when
        handler.onAuthenticationFailure(request, response, authenticationException);

        // then
        final ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        assertTrue(cookieCaptor.getValue().getSecure(), "Cookie must be Secure");
    }

    @Test
    @DisplayName("onAuthenticationFailure() should add a JWT clearing cookie with an empty value")
    void testOnAuthenticationFailure_addsClearingCookieWithEmptyValue() throws Exception {
        // when
        handler.onAuthenticationFailure(request, response, authenticationException);

        // then
        final ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        assertEquals("", cookieCaptor.getValue().getValue(), "Cookie value must be empty string");
    }

    // -----------------------------------------------------------------------
    // Session cleanup
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("onAuthenticationFailure() should remove 'jwtToken-backoffice' from session")
    void testOnAuthenticationFailure_removesJwtFromSession() throws Exception {
        // when
        handler.onAuthenticationFailure(request, response, authenticationException);

        // then
        verify(sessionService).removeAttribute("jwtToken-backoffice");
    }

    @Test
    @DisplayName("onAuthenticationFailure() should not interact with session for any other attribute")
    void testOnAuthenticationFailure_onlyRemovesJwtAttribute() throws Exception {
        // when
        handler.onAuthenticationFailure(request, response, authenticationException);

        // then
        verify(sessionService, times(1)).removeAttribute(any());
        verify(sessionService, never()).setAttribute(any(), any());
    }

    // -----------------------------------------------------------------------
    // Delegation order
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("onAuthenticationFailure() should add cookie BEFORE delegating to super")
    void testOnAuthenticationFailure_addsCookieBeforeCallingSuper() throws Exception {
        final MockHttpServletResponse realResponse = new MockHttpServletResponse();
        final List<Cookie> cookiesSeenBySuper = new ArrayList<>();
        // the super class reads the cookies of the request
        when(request.getCookies()).thenAnswer(invocation -> {
            verify(sessionService).removeAttribute("jwtToken-backoffice");
            cookiesSeenBySuper.add(realResponse.getCookie("jwtToken-backoffice"));
            return new Cookie[0];
        });

        handler.onAuthenticationFailure(request, realResponse, authenticationException);

        assertFalse(cookiesSeenBySuper.isEmpty(), "The super class must be called");
        assertNotNull(cookiesSeenBySuper.getFirst(), "The cookie must be there before the super class is called");
        assertTrue(cookiesSeenBySuper.getFirst().getSecure(), "Cookie must be Secure");
    }
}

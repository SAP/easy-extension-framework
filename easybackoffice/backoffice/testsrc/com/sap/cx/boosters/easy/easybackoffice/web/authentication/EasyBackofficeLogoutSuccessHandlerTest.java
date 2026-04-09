/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackoffice.web.authentication;

import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;
import de.hybris.bootstrap.annotations.UnitTest;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.security.core.Authentication;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

/**
 * Unit tests for {@link EasyBackofficeLogoutSuccessHandler}.
 */
@UnitTest
public class EasyBackofficeLogoutSuccessHandlerTest {

    @InjectMocks
    private EasyBackofficeLogoutSuccessHandler logoutSuccessHandler;

    @Mock
    private EasyLoginService easyLoginService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private Authentication authentication;

    @Before
    public void setUp() throws Exception {
        openMocks(this).close();
        logoutSuccessHandler.setEasyLoginService(easyLoginService);
        // Set default redirect URL to avoid NPE in super.handle
        logoutSuccessHandler.setDefaultTargetUrl("/");
    }

    @Test
    public void testOnLogoutSuccess_doesNotThrow_whenCookiesArrayIsNull() throws IOException, ServletException {
        // given - no cookies at all
        when(request.getCookies()).thenReturn(null);

        // when / then - should not throw NullPointerException
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);
        verify(easyLoginService, never()).addJwtToBlacklist(anyString());
    }

    @Test
    public void testOnLogoutSuccess_doesNotThrow_whenCookiesArrayIsEmpty() throws IOException, ServletException {
        // given
        when(request.getCookies()).thenReturn(new Cookie[0]);

        // when / then
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);
        verify(easyLoginService, never()).addJwtToBlacklist(anyString());
    }

    @Test
    public void testOnLogoutSuccess_blacklistsToken_whenJwtCookiePresent() throws IOException, ServletException {
        // given
        final String jwtValue = "test-jwt-token";
        final Cookie jwtCookie = new Cookie("jwtToken-backoffice", jwtValue);
        when(request.getCookies()).thenReturn(new Cookie[]{jwtCookie});

        // when
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);

        // then
        verify(easyLoginService).addJwtToBlacklist(jwtValue);
    }

    @Test
    public void testOnLogoutSuccess_addsCookieWithMaxAgeZero_whenJwtCookiePresent() throws IOException, ServletException {
        // given
        final Cookie jwtCookie = new Cookie("jwtToken-backoffice", "some-token");
        when(request.getCookies()).thenReturn(new Cookie[]{jwtCookie});

        // when
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);

        // then - a clearing cookie should be added to the response
        ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        final Cookie addedCookie = cookieCaptor.getValue();
        assertEquals("jwtToken-backoffice", addedCookie.getName());
        assertEquals(0, addedCookie.getMaxAge());
        assertEquals("/", addedCookie.getPath());
    }

    @Test
    public void testOnLogoutSuccess_ignoresCookiesOtherThanJwt() throws IOException, ServletException {
        // given - only non-JWT cookies present
        final Cookie otherCookie = new Cookie("session", "abc");
        when(request.getCookies()).thenReturn(new Cookie[]{otherCookie});

        // when
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);

        // then - JWT service should not be called
        verify(easyLoginService, never()).addJwtToBlacklist(anyString());
        verify(response, never()).addCookie(any());
    }
}


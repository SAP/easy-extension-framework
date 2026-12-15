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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.io.IOException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EasyBackofficeLogoutSuccessHandler}.
 */
@UnitTest
@ExtendWith(MockitoExtension.class)
@DisplayName("EasyBackofficeLogoutSuccessHandler Unit Tests")
class EasyBackofficeLogoutSuccessHandlerTest {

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

    @BeforeEach
    void setUp() {
        logoutSuccessHandler.setEasyLoginService(easyLoginService);
        // Set default redirect URL to avoid NPE in super.handle
        logoutSuccessHandler.setDefaultTargetUrl("/");
    }

    // -----------------------------------------------------------------------
    // No-JWT-cookie scenarios (parameterised)
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "[{index}] cookies={0} → JWT service must NOT be called")
    @MethodSource("noCookieScenarios")
    @DisplayName("onLogoutSuccess() should not call JWT blacklist when no JWT cookie is present")
    void testOnLogoutSuccess_doesNotBlacklist_whenNoJwtCookiePresent(
            String scenarioName, Cookie[] cookies) throws IOException, ServletException {
        // given
        when(request.getCookies()).thenReturn(cookies);

        // when
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);

        // then
        verify(easyLoginService, never()).addJwtToBlacklist(anyString());
    }

    static Stream<Arguments> noCookieScenarios() {
        return Stream.of(
                Arguments.of("null cookies array", null),
                Arguments.of("empty cookies array", new Cookie[0]),
                Arguments.of("only non-JWT cookie", new Cookie[]{new Cookie("session", "abc")})
        );
    }

    // -----------------------------------------------------------------------
    // JWT cookie present
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("onLogoutSuccess() should add JWT value to blacklist when JWT cookie is present")
    void testOnLogoutSuccess_blacklistsToken_whenJwtCookiePresent() throws IOException, ServletException {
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
    @DisplayName("onLogoutSuccess() should add a clearing cookie (maxAge=0, path='/') for the JWT cookie")
    void testOnLogoutSuccess_addsCookieWithMaxAgeZero_whenJwtCookiePresent() throws IOException, ServletException {
        // given
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("jwtToken-backoffice", "some-token")});

        // when
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);

        // then
        final ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(cookieCaptor.capture());
        final Cookie addedCookie = cookieCaptor.getValue();
        assertEquals("jwtToken-backoffice", addedCookie.getName());
        assertEquals(0, addedCookie.getMaxAge());
        assertEquals("/", addedCookie.getPath());
    }

    @Test
    @DisplayName("onLogoutSuccess() should not add clearing cookie when no JWT cookie is present")
    void testOnLogoutSuccess_ignoresCookiesOtherThanJwt() throws IOException, ServletException {
        // given – only non-JWT cookies present
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie("session", "abc")});

        // when
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);

        // then
        verify(easyLoginService, never()).addJwtToBlacklist(anyString());
        verify(response, never()).addCookie(any());
    }

    @Test
    @DisplayName("onLogoutSuccess() should process JWT cookie among mixed cookies and ignore others")
    void testOnLogoutSuccess_processesMixedCookies() throws IOException, ServletException {
        // given – JWT cookie mixed with other cookies
        final String jwtValue = "my-jwt";
        final Cookie[] cookies = {
                new Cookie("session", "sess-id"),
                new Cookie("jwtToken-backoffice", jwtValue),
                new Cookie("preference", "dark")
        };
        when(request.getCookies()).thenReturn(cookies);

        // when
        logoutSuccessHandler.onLogoutSuccess(request, response, authentication);

        // then
        verify(easyLoginService).addJwtToBlacklist(jwtValue);
        final ArgumentCaptor<Cookie> captor = ArgumentCaptor.forClass(Cookie.class);
        verify(response).addCookie(captor.capture());
        assertEquals("jwtToken-backoffice", captor.getValue().getName());
    }
}

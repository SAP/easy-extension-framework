/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.method.HandlerMethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
class EasyConsoleRoleInterceptorTest {

    private final EasyConsoleRoleInterceptor interceptor = new EasyConsoleRoleInterceptor();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest(name = "{0} calls {1}: {2}")
    @CsvSource({
            "ROLE_HAC_CONSOLE_EASY_VIEWER, look, true",
            "ROLE_HAC_CONSOLE_EASY_VIEWER, change, false",
            "ROLE_HAC_CONSOLE_EASY_ADMIN, change, true",
            "ROLE_HAC_CONSOLE_EASY_MANAGER, change, true",
            "ROLE_ADMINGROUP, change, true",
            "ROLE_HAC_MONITORING_MEMORY, look, false"
    })
    void preHandle_checksTheRolesOfTheMethodBeforeThoseOfTheClass(final String role, final String method, final boolean allowed) throws Exception {
        signIn(role);

        assertEquals(allowed, call(new EasyController(), method));
        assertEquals(allowed ? 200 : 403, response.getStatus());
        // An error page of the console would answer a POST with another status
        assertNull(response.getErrorMessage());
        assertEquals(allowed, response.getContentAsString().isEmpty());
    }

    @Test
    void preHandle_controllerWithoutRoles_isOnlyForAdministrators() throws Exception {
        signIn("ROLE_HAC_CONSOLE_EASY_ADMIN");
        assertFalse(call(new ForgottenController(), "look"));

        signIn("ROLE_ADMINGROUP");
        assertTrue(call(new ForgottenController(), "look"));
    }

    @Test
    void preHandle_withoutUser_isRefused() throws Exception {
        assertFalse(call(new EasyController(), "look"));
    }

    @Test
    void preHandle_refusedPage_isReadable() throws Exception {
        signIn("ROLE_HAC_MONITORING_MEMORY");
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept", "text/html,application/xhtml+xml,*/*;q=0.8");

        assertFalse(interceptor.preHandle(request, response, new HandlerMethod(new EasyController(), "look")));

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentType().startsWith("text/html"));
        assertTrue(response.getContentAsString().contains("<h1>No access to this page</h1>"));
    }

    @Test
    void preHandle_otherControllers_areLeftAlone() throws Exception {
        assertTrue(call(new OtherController(), "look"));
        assertTrue(interceptor.preHandle(new MockHttpServletRequest(), response, new Object()));
    }

    private static void signIn(final String role) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", "", role));
    }

    private boolean call(final Object controller, final String method) throws Exception {
        return interceptor.preHandle(new MockHttpServletRequest(), response, new HandlerMethod(controller, method));
    }

    @RequestMapping("/easyhac/test")
    @Secured({EasyConsoleRoles.ADMIN, EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER, EasyConsoleRoles.EASY_VIEWER})
    static class EasyController {
        public void look() {
            // Only the annotations are tested
        }

        @Secured({EasyConsoleRoles.ADMIN, EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER})
        public void change() {
            // Only the annotations are tested
        }
    }

    @RequestMapping("/easyhac/forgotten")
    static class ForgottenController {
        public void look() {
            // Only the annotations are tested
        }
    }

    @RequestMapping("/monitoring")
    @Secured("ROLE_OTHER")
    static class OtherController {
        public void look() {
            // Only the annotations are tested
        }
    }
}

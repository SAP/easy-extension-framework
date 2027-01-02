/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;

/**
 * Checks the roles in the annotation {@link Secured} of the Easy controllers of the administration console.
 * <p>
 * The administration console evaluates security annotations only for the beans of its root context. Controllers are in
 * the context of the servlet, where such an annotation alone has no effect. Without an annotation, only administrators
 * may call a controller.
 */
public class EasyConsoleRoleInterceptor implements HandlerInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(EasyConsoleRoleInterceptor.class);
    private static final String BASE_PATH = "/easyhac";
    private static final String FORBIDDEN_PAGE = """
            <!DOCTYPE html>
            <html lang="en">
            <head><title>No access to this page</title><meta name="viewport" content="width=device-width, initial-scale=1"></head>
            <body>
            <h1>No access to this page</h1>
            <p>To look at the easy extensions of this shop, you need the group hac_console_easy_viewer. \
            To install, reload or uninstall them, you need the group hac_console_easy_admin.</p>
            </body>
            </html>
            """;

    @Override
    public boolean preHandle(@NonNull final HttpServletRequest request, @NonNull final HttpServletResponse response,
                             @NonNull final Object handler) throws IOException {
        if (!(handler instanceof HandlerMethod method) || !isEasyController(method.getBeanType())
                || hasOneOf(rolesFor(method))) {
            return true;
        }
        LOG.warn("Refused a call of {}: the user has none of the roles for it.", method.getShortLogMessage());
        // Not sendError: the console forwards errors to its sign-in page, which answers a POST with 405
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        final String accept = request.getHeader(HttpHeaders.ACCEPT);
        if (accept != null && accept.contains(MediaType.TEXT_HTML_VALUE)) {
            // A person has opened a link to a page
            response.setContentType(MediaType.TEXT_HTML_VALUE + ";charset=UTF-8");
            response.getWriter().write(FORBIDDEN_PAGE);
        } else {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"message\":\"You do not have the role for this action.\"}");
        }
        return false;
    }

    private static boolean isEasyController(final Class<?> controller) {
        final RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(controller, RequestMapping.class);
        return mapping != null && Arrays.stream(mapping.path())
                .anyMatch(path -> path.equals(BASE_PATH) || path.startsWith(BASE_PATH + "/"));
    }

    private static Set<String> rolesFor(final HandlerMethod method) {
        Secured secured = method.getMethodAnnotation(Secured.class);
        if (secured == null) {
            secured = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), Secured.class);
        }
        return secured == null ? Set.of(EasyConsoleRoles.ADMIN) : Set.of(secured.value());
    }

    private static boolean hasOneOf(final Set<String> roles) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream().anyMatch(authority -> roles.contains(authority.getAuthority()));
    }
}

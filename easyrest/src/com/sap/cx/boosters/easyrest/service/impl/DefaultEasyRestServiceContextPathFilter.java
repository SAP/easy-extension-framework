package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

public class DefaultEasyRestServiceContextPathFilter implements EasyRestServiceFilter {

    private String contextPath;

    private EndpointType endpointType;

    protected String getContextPath() {
        return contextPath;
    }

    protected EndpointType getEndpointType() {
        return endpointType;
    }

    public void setContextPath(String contextPath) {
        this.contextPath = contextPath;
    }

    public void setEndpointType(EndpointType endpointType) {
        this.endpointType = endpointType;
    }

    protected HttpServletRequest getRequest() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }

    /**
     * Returns {@code true} when the given {@code endpointType} matches the configured one.
     * <p>
     * When an active HTTP request is available (e.g. during a normal API call) the filter
     * additionally verifies that the request's context path matches the configured
     * {@code contextPath}.  When there is no active request (e.g. during Swagger / OpenAPI
     * generation at startup or inside integration tests) the context-path check is skipped
     * and only the endpoint-type is evaluated, so that all services of the matching type
     * are included.
     * </p>
     */
    @Override
    public boolean test(EndpointType endpointType) {
        if (!getEndpointType().equals(endpointType)) {
            return false;
        }
        try {
            return getRequest().getContextPath().equals(getContextPath());
        } catch (IllegalStateException e) {
            // No active HTTP request context (e.g. Swagger generation, integration tests).
            // Fall back to endpoint-type-only matching.
            return true;
        }
    }
}

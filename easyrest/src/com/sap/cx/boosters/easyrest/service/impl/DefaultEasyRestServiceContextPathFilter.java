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

    @Override
    public boolean test(EndpointType endpointType) {
        return getEndpointType().equals(endpointType) && getRequest().getContextPath().equals(getContextPath());
    }
}

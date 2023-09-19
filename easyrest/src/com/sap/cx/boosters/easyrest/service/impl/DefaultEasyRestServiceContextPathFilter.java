package com.sap.cx.boosters.easyrest.service.impl;

import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

public class DefaultEasyRestServiceContextPathFilter implements EasyRestServiceFilter {

    private final String contextPath;

    private final EndpointType endpointType;

    public DefaultEasyRestServiceContextPathFilter(String contextPath, EndpointType endpointType) {
        this.contextPath = contextPath;
        this.endpointType = endpointType;
    }

    protected String getContextPath() {
        return contextPath;
    }

    protected EndpointType getEndpointType() {
        return endpointType;
    }

    protected HttpServletRequest getRequest() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }

    @Override
    public boolean test(EndpointType endpointType) {
        return getEndpointType().equals(endpointType) && getRequest().getContextPath().equals(getContextPath());
    }
}

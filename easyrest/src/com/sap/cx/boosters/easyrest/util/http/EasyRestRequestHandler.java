/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.util.http;

import com.sap.cx.boosters.easyrest.enums.EndpointType;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestPathMethod;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.EasyRestServiceFilter;
import de.hybris.platform.servicelayer.model.ModelService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class EasyRestRequestHandler {
    private static final Logger LOG = LoggerFactory.getLogger(EasyRestRequestHandler.class);

    @Autowired
    private EasyRestService easyRestService;

    @Autowired
    private ModelService modelService;

    private EasyRestServiceFilter easyRestServiceFilter;

    private int maxBodySize;

    protected EasyRestServiceFilter getEasyRestServiceFilter() {
        return easyRestServiceFilter;
    }

    public void setEasyRestServiceFilter(EasyRestServiceFilter easyRestServiceFilter) {
        this.easyRestServiceFilter = easyRestServiceFilter;
    }

    /** @param maxBodySize the largest body of a request in bytes, 0 for no limit */
    public void setMaxBodySize(final int maxBodySize) {
        this.maxBodySize = maxBodySize;
    }

    public String getMethod() {
        return getRequest().getMethod().toUpperCase(Locale.ENGLISH).trim();
    }

    public String getPath() {
        String path = getRequest().getServletPath();
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        return path;
    }

    public String getContentType() {
        String contentType = getRequest().getContentType();
        if (getRequest().getContentType() != null) {
            contentType = contentType.toLowerCase(Locale.ENGLISH).trim();
        }
        return contentType;
    }

    public Map<String, String[]> getParameters() {
        return getRequest().getParameterMap();
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getPathParameters() {
        return (Map<String, String>) getRequest().getAttribute("EasyRestRequestHandlerPathParameters");
    }

    public Map<String, String> getHeaders() {
        Map<String, String> map = new HashMap<>();

        Enumeration<String> headerNames = getRequest().getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String key = headerNames.nextElement();
            String value = getRequest().getHeader(key);
            map.put(key, value);
        }

        return map;
    }

    public String getBody() {
        //We need to cache the value into the request as EasyRestServletRequestWrapper will flush the input stream at the first call.
        String body = (String) getRequest().getAttribute("EasyRestRequestHandlerBody");
        if (body == null) {
            EasyRestServletRequestWrapper wrapper = null;
            try {
                wrapper = new EasyRestServletRequestWrapper(getRequest(), maxBodySize);
            } catch (IOException e) {
                LOG.debug(e.getMessage(), e);
            }
            if (null != wrapper) {
                body = wrapper.getBody();
                getRequest().setAttribute("EasyRestRequestHandlerBody", body);
            }
        }
        return body;
    }

    public Collection<Part> getParts() {
        Collection<Part> parts = null;
        String contentType = getContentType();

        //Check to avoid org.apache.tomcat.util.http.fileupload.impl.InvalidContentTypeException when calling getRequest().getParts()
        if (contentType != null && contentType.startsWith("multipart/form-data")) {
            try {
                parts = getRequest().getParts();
            } catch (IOException | ServletException e) {
                LOG.debug(e.getMessage(), e);
            }
        }
        return parts;
    }

    public Map<EasyRestPathMethod, Map<String, String>> findEasyRestByPath() {
        final Map<EasyRestPathMethod, Map<String, String>> easyRestsByPath = easyRestService.getEasyRestsByPath(getPath());
        return easyRestsByPath.entrySet() //
                .stream() //
                .filter(entry -> filterEasyRestPathMethod(entry.getKey())) //
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private boolean filterEasyRestPathMethod(EasyRestPathMethod easyRestPathMethod) {
        final EndpointType endpointType = easyRestPathMethod.getEndpointType();
        return endpointType == null || getEasyRestServiceFilter().test(endpointType);
    }

    public EasyRestModel getEasyRest() {
        //We cache the value into the request for better for performance
        EasyRestModel easyRest = (EasyRestModel) getRequest().getAttribute("EasyRestRequestHandlerEasyRest");
        if (easyRest == null) {
            Map<EasyRestPathMethod, Map<String, String>> easyRests = findEasyRestByPath();

            //Check Easy REST method
            for (Map.Entry<EasyRestPathMethod, Map<String, String>> easyRestMatchingMethod : easyRests.entrySet()) {
                var localMethod = easyRestMatchingMethod.getKey().getMethod().toString();
                LOG.debug("Easyrest method:{}", localMethod);

                if (localMethod.equals(getMethod())) {
                    easyRest = modelService.get(easyRestMatchingMethod.getKey().getPk());

                    //Add Path Parameters
                    LOG.debug("Add parameters: {}", easyRestMatchingMethod.getValue());
                    getRequest().setAttribute("EasyRestRequestHandlerPathParameters", easyRestMatchingMethod.getValue());
                    break;
                }
            }

            if (easyRest == null) {
                LOG.debug("Invalid method");
            }
            getRequest().setAttribute("EasyRestRequestHandlerEasyRest", easyRest);
        }
        return easyRest;
    }

    /**
     * Gets the service for the path of the request and another method than the one of the request. A browser asks with
     * the method OPTIONS first and names the method that it wants to use in a header. The result is not kept in the
     * request: it is not the service that the request calls.
     *
     * @param method the HTTP method
     * @return the service, or null if there is none
     */
    public EasyRestModel getEasyRestForMethod(final String method) {
        for (final EasyRestPathMethod easyRest : findEasyRestByPath().keySet()) {
            if (easyRest.getMethod().toString().equalsIgnoreCase(method)) {
                return modelService.get(easyRest.getPk());
            }
        }
        return null;
    }

    protected HttpServletRequest getRequest() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }
}

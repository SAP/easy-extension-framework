/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.filter;

import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.EasyRestCSRFTokenValidator;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import com.sap.cx.boosters.easyrest.service.impl.DefaultEasyRestService;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import org.apache.commons.lang.BooleanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import javax.ws.rs.core.MediaType;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Collection;
import java.util.Map;

public class EasyRestRequestValidatorFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestRequestValidatorFilter.class);
    public static final String INVALID_CONTENT_TYPE = "Invalid content type";
    private EasyRestService easyRestService;
    private EasyRestCSRFTokenValidator csrfTokenValidator;

    private EasyRestRequestHandler requestHandler;

    @Override
    protected void doFilterInternal(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, FilterChain filterChain) throws ServletException, IOException {
        logRequest();

        String path = httpServletRequest.getServletPath();

        //Redirect to /swagger-ui/
        if ("/swagger-ui".equals(path)) {
            redirectToSwaggerUI(httpServletRequest, httpServletResponse);
            return;
        }

        //Do not handle with this filter
        if (path.contains("/swagger-ui/")) {
            super.doFilter(httpServletRequest, httpServletResponse, filterChain);
            return;
        }

        if (!checkServiceFound(httpServletResponse)) {
            return;
        }
        if (!checkServiceForMethodFound(httpServletResponse)) {
            return;
        }
        if (!checkValidCSRFToken(httpServletRequest, httpServletResponse)) {
            return;
        }
        if (!checkSecure(httpServletRequest, httpServletResponse)) {
            return;
        }
        if (!checkValidRequestFormat(httpServletResponse)) {
            return;
        }
        logResponse(httpServletResponse);

        filterChain.doFilter(httpServletRequest, httpServletResponse);
    }

    private void redirectToSwaggerUI(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) throws IOException {
        ServletUriComponentsBuilder builder = ServletUriComponentsBuilder.fromRequest(httpServletRequest);
        final String uri = String.format("%s/", builder.build().getPath());
        builder.replacePath(uri);
        httpServletResponse.sendRedirect(uri);
    }

    private void logRequest() {
        String method = requestHandler.getMethod();
        String ctxPath = requestHandler.getPath();
        String contentType = requestHandler.getContentType();
        Map<String, String[]> parameters = requestHandler.getParameters();
        Map<String, String> requestHeaders = requestHandler.getHeaders();
        String body = requestHandler.getBody();
        Collection<Part> parts = requestHandler.getParts();

        LOG.debug("path:{}\n content-type:{}\n method:{}\n parameters:{}\n headers:{}\n parts: {}\n body:{}\n", ctxPath, contentType, method, parameters, requestHeaders, parts, body);
    }

    private void logResponse(HttpServletResponse httpServletResponse) {
        LOG.debug("Inspecting Servlet Response BEFORE.\n Status: {}\n Content-Type: {}\n Buffer Size: {}\n Header Names: {}\n", httpServletResponse.getStatus(), httpServletResponse.getContentType(), httpServletResponse.getBufferSize(), httpServletResponse.getHeaderNames());

    }

    private boolean checkServiceFound(HttpServletResponse httpServletResponse) throws IOException {
        // Check if service exists
        final Map<DefaultEasyRestService.EasyRestPathMethod, Map<String, String>> easyRestByPath = requestHandler.findEasyRestByPath();

        if (easyRestByPath.size() == 0) {
            LOG.debug("Service not found {}", requestHandler.getPath());
            sendError(httpServletResponse, HttpStatus.NOT_FOUND.value(), "Service not found");
            return false;
        }
        return true;
    }

    private boolean checkServiceForMethodFound(HttpServletResponse httpServletResponse) throws IOException {
        // Check if service can be invoked with the current HTTP method
        final EasyRestModel easyrest = requestHandler.getEasyRest();
        if (easyrest == null) {
            LOG.debug("Invalid method");
            sendError(httpServletResponse, HttpStatus.NOT_FOUND.value(), "Invalid method");
            return false;
        }
        return true;
    }

    private boolean checkValidCSRFToken(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) throws IOException {
        // Check if CSRF is enabled for this service and if CSRF token is valid
        Boolean isCSRFTokenValidForRequest = csrfTokenValidator.validate(httpServletRequest, httpServletResponse);
        LOG.debug("CSRF token validation returned with {}", isCSRFTokenValidForRequest);

        final EasyRestModel easyrest = requestHandler.getEasyRest();
        if (easyrest.isCSRF() && BooleanUtils.isFalse(isCSRFTokenValidForRequest)) {
            LOG.debug("Checking CSRF token for this request at {}", easyrest.getName());
            sendError(httpServletResponse, HttpStatus.FORBIDDEN.value(), "Invalid CSRF token");
            return false;
        }
        return true;
    }

    private boolean checkSecure(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) throws IOException {
        final EasyRestModel easyrest = requestHandler.getEasyRest();

        if (easyrest.isSSL() && !httpServletRequest.isSecure()) {
            LOG.debug("Should be secured");
            sendError(httpServletResponse, HttpStatus.BAD_REQUEST.value(), "Should be secured");
            return false;
        }
        return true;
    }

    private boolean checkValidRequestFormat(HttpServletResponse httpServletResponse) throws IOException {
        final EasyRestModel easyrest = requestHandler.getEasyRest();
        String formatError = checkValidRequestFormatInternal(easyrest, requestHandler.getContentType(), requestHandler.getMethod(), requestHandler.getBody());
        if (formatError != null) {
            sendError(httpServletResponse, HttpStatus.BAD_REQUEST.value(), formatError);
            return false;
        }
        return true;
    }

    private String checkValidRequestFormatInternal(EasyRestModel easyrest, String contentType, String method, String body) {
        if (contentType == null || contentType.isEmpty()) {
            return null;
        }

        //Ignore if this is not “create” or “update” operations
        if (!(method.equals(HttpMethod.POST.toString()) || method.equals(HttpMethod.PUT.toString()) || method.equals(HttpMethod.PATCH.toString()))) {
            return null;
        }

        //check format
        RequestDataFormat format = easyrest.getFormat();

        return validateFormat(contentType, body, format);
    }

    private String validateFormat(String contentType, String body, RequestDataFormat format) {
        String status = null;
        if (format.equals(RequestDataFormat.JSON)) {
            status = checkJSONRequestFormat(contentType, body);
        } else if (format.equals(RequestDataFormat.XML)) {
            status = checkXmlRequestFormat(contentType, body);
        } else if (format.equals(RequestDataFormat.FORM) && !contentType.startsWith(MediaType.APPLICATION_FORM_URLENCODED)) {
            LOG.debug(INVALID_CONTENT_TYPE);
            status = INVALID_CONTENT_TYPE;
        } else if (format.equals(RequestDataFormat.MULTIPART) && !contentType.startsWith(MediaType.MULTIPART_FORM_DATA)) {
            LOG.debug(INVALID_CONTENT_TYPE);
            status = INVALID_CONTENT_TYPE;
        }
        return status;
    }

    private String checkJSONRequestFormat(final String contentType, final String body) {
        if (!contentType.startsWith(MediaType.APPLICATION_JSON)) {
            LOG.debug(INVALID_CONTENT_TYPE);
            return INVALID_CONTENT_TYPE;
        }

        //check JSON format
        if (easyRestService.isValidJSON(body)) {
            LOG.debug("Invalid JSON format");
            return "Invalid JSON format";
        }
        return null;
    }

    private String checkXmlRequestFormat(final String contentType, final String body) {
        if (!contentType.startsWith(MediaType.APPLICATION_XML)) {
            LOG.debug(INVALID_CONTENT_TYPE);
            return INVALID_CONTENT_TYPE;
        }

        if (!easyRestService.isValidXML(body)) {
            LOG.debug("Invalid XML format");
            return "Invalid XML format";
        }
        return null;
    }

    private void sendError(HttpServletResponse httpServletResponse, int httpCode, String message) throws IOException {
        httpServletResponse.setStatus(httpCode);
        final PrintWriter writer = httpServletResponse.getWriter();
        writer.write(message);
        writer.flush();
    }

    public void setEasyRestService(EasyRestService easyRestService) {
        this.easyRestService = easyRestService;
    }

    public void setCsrfTokenValidator(EasyRestCSRFTokenValidator csrfTokenValidator) {
        this.csrfTokenValidator = csrfTokenValidator;
    }

    public void setRequestHandler(EasyRestRequestHandler requestHandler) {
        this.requestHandler = requestHandler;
    }
}

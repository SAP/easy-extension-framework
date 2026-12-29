/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.security;

import com.google.gson.JsonObject;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

public class EasyRestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestAuthenticationEntryPoint.class);
    private static final String BASIC_AUTH_REALM = "EasyRest";
    private static final String DEFAULT_CONTENT_TYPE = MediaType.APPLICATION_JSON_VALUE;

    private EasyRestRequestHandler requestHandler;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException {

        if (response.getStatus() != HttpServletResponse.SC_FORBIDDEN) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
        }

        if (authException != null) {
            LOG.debug("[EasyRestAuthenticationEntryPoint] Authentication failed: {}", authException.getMessage());
        }
        String message = "Authentication required";
        String contentType = DEFAULT_CONTENT_TYPE;

        if (requestHandler != null) {
            try {
                final EasyRestModel easyRest = requestHandler.getEasyRest();
                if (easyRest != null) {
                    // Honor the content type configured on the EasyRest endpoint
                    if (easyRest.getContentTypeText() != null) {
                        contentType = easyRest.getContentTypeText();
                    }
                    // If Basic Auth, add WWW-Authenticate challenge header
                    if (AuthenticationMethod.BASIC_AUTH == easyRest.getAuthenticationMethod()) {
                        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"" + BASIC_AUTH_REALM + "\"");
                        message = "Basic Auth Required";
                    }
                }
            } catch (Exception ignored) {
                // Fallback: cannot resolve EasyRest model at this point
            }
        }

        response.setContentType(contentType + ";charset=UTF-8");
        response.getWriter().write(buildErrorBody(message, contentType));
    }

    private String buildErrorBody(final String message, final String contentType) {
        if (contentType != null && contentType.contains(MediaType.APPLICATION_XML_VALUE)) {
            return "<error><message>" + escapeXml(message) + "</message></error>";
        } else if (contentType != null && (contentType.contains(MediaType.TEXT_PLAIN_VALUE)
                || contentType.contains(MediaType.TEXT_HTML_VALUE))) {
            return message;
        } else {
            // Default: JSON
            final JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("message", message);
            return jsonObject.toString();
        }
    }

    private String escapeXml(final String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    public void setRequestHandler(EasyRestRequestHandler requestHandler) {
        this.requestHandler = requestHandler;
    }
}

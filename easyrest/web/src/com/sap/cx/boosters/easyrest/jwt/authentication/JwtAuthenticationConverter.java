/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.jwt.authentication;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.authentication.AuthenticationConverter;

public class JwtAuthenticationConverter implements AuthenticationConverter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final int BEARER_TOKEN_LENGTH = BEARER_PREFIX.length();

    private final EasyRestRequestHandler requestHandler;

    public JwtAuthenticationConverter(EasyRestRequestHandler requestHandler) {
        this.requestHandler = requestHandler;
    }

    @Override
    public JwtAuthenticationToken convert(HttpServletRequest request) {
        var easyRest = requestHandler.getEasyRest();
        if (easyRest == null || easyRest.getAuthenticationMethod() != AuthenticationMethod.JWT) {
            return null;
        }

        final String bearerToken = request.getHeader("Authorization");

        if (StringUtils.isBlank(bearerToken) || !bearerToken.startsWith(BEARER_PREFIX)) {
            throw new BadCredentialsException("JWT token is required.");
        }

        final String jwtToken = bearerToken.substring(BEARER_TOKEN_LENGTH).strip();
        if (jwtToken.isEmpty()) {
            throw new BadCredentialsException("JWT token is required.");
        }

        var authentication = new JwtAuthenticationToken(null, jwtToken, null);
        authentication.setDetails(easyRest);
        return authentication;
    }
}

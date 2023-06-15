/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.security;

import org.apache.commons.lang3.StringUtils;
import org.springframework.security.web.authentication.AuthenticationConverter;

import javax.servlet.http.HttpServletRequest;

public class JwtAuthenticationConverter implements AuthenticationConverter {
    
	private static final int BEARER_TOKEN_LENGTH = "Bearer ".length();
	
	@Override
    public JwtAuthenticationToken convert(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");

        // Authentication failed
        if(StringUtils.isBlank(bearerToken) || bearerToken.length() <= BEARER_TOKEN_LENGTH) {
            return null;
        }

        var jwtToken = bearerToken.substring(BEARER_TOKEN_LENGTH);

        return new JwtAuthenticationToken(null, jwtToken, null);
    }
}

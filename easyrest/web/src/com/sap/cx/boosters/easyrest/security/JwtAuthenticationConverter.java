package com.sap.cx.boosters.easyrest.security;

import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationConverter;

import javax.servlet.http.HttpServletRequest;

public class JwtAuthenticationConverter implements AuthenticationConverter {
    @Override
    public JwtAuthenticationToken convert(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");

        // Authentication failed
        if(StringUtils.isBlank(bearerToken)) {
            return null;
        }

        String jwtToken = bearerToken.substring("Bearer ".length());
        JwtAuthenticationToken jwtAuthenticationToken = new JwtAuthenticationToken(null, jwtToken, null);

        return jwtAuthenticationToken;
    }
}

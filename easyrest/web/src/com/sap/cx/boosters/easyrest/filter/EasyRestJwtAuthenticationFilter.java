/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.filter;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.EasyRestAuthenticationDetails;
import com.sap.cx.boosters.easyrest.security.JwtAuthenticationConverter;
import com.sap.cx.boosters.easyrest.security.JwtAuthenticationToken;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.util.Assert;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyRestJwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestJwtAuthenticationFilter.class);
    private final JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
    private AuthenticationEntryPoint authenticationEntryPoint;
    private AuthenticationManager authenticationManager;
    
	private EasyRestRequestHandler requestHandler;

    @Override
    public void afterPropertiesSet() {
        Assert.notNull(this.authenticationManager, "An AuthenticationManager is required");
        Assert.notNull(this.authenticationEntryPoint, "An AuthenticationEntryPoint is required");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, FilterChain filterChain) throws ServletException, IOException {

        //Retrieve the EasyRest item as query its configured AuthenticationMethod
        EasyRestModel easyRestModel = requestHandler.getEasyRest();

        if(easyRestModel != null && easyRestModel.getAuthenticationMethod().equals(AuthenticationMethod.JWT)) {
            try {
                JwtAuthenticationToken authRequest = this.jwtAuthenticationConverter.convert(httpServletRequest);
                if (authRequest == null) {
                    //Should throw Authentication Exception here.
                    throw new AuthenticationCredentialsNotFoundException("JWT Token Required");
                }

                authRequest.setDetails(new EasyRestAuthenticationDetails(easyRestModel));
                LOG.debug("JWT Authorization header found for user '{}'", authRequest.getDetails());

                Authentication authResult = this.authenticationManager.authenticate(authRequest);

                LOG.debug("Authentication success: {}", authResult);

                SecurityContextHolder.getContext().setAuthentication(authResult);

            } catch (AuthenticationException failed) {
                SecurityContextHolder.clearContext();
                LOG.debug("Authentication request for failed: {}", failed);
                this.authenticationEntryPoint.commence(httpServletRequest, httpServletResponse, failed);
                return;
            }
        }
        filterChain.doFilter(httpServletRequest, httpServletResponse);
    }

    public AuthenticationManager getAuthenticationManager() {
        return authenticationManager;
    }

    public void setAuthenticationManager(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    public AuthenticationEntryPoint getAuthenticationEntryPoint() {
        return authenticationEntryPoint;
    }

    public void setAuthenticationEntryPoint(AuthenticationEntryPoint authenticationEntryPoint) {
        this.authenticationEntryPoint = authenticationEntryPoint;
    }
    
    public void setRequestHandler(EasyRestRequestHandler requestHandler) {
        this.requestHandler = requestHandler;
    }    
}

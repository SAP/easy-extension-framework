/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.filter;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationConverter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyRestBasicAuthenticationFilter extends BasicAuthenticationFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestBasicAuthenticationFilter.class);
    
	private EasyRestRequestHandler requestHandler;

    public EasyRestBasicAuthenticationFilter(AuthenticationManager authenticationManager, AuthenticationEntryPoint authenticationEntryPoint) {
        super(authenticationManager, authenticationEntryPoint);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        try {

            //retrieve the EasyRest item as query its configured AuthenticationMethod
            EasyRestModel easyRestModel = requestHandler.getEasyRest();

            if (easyRestModel != null && easyRestModel.getAuthenticationMethod().equals(AuthenticationMethod.BASIC_AUTH)) {
                //if BasicAuth Header is not found, then it should throw exception and fail the authentication
                UsernamePasswordAuthenticationToken authRequest = new BasicAuthenticationConverter().convert(request);
                if (authRequest == null) {
                    throw new AuthenticationCredentialsNotFoundException("Basic Auth Required");
                }

                super.doFilterInternal(request, response, chain);
            } else {
                chain.doFilter(request, response);
            }
        } catch (AuthenticationException failed) {
            SecurityContextHolder.clearContext();
            LOG.debug("Authentication request for failed: {}", failed);
            this.onUnsuccessfulAuthentication(request, response, failed);
            getAuthenticationEntryPoint().commence(request, response, failed);
        }
    }
    
    public void setRequestHandler(EasyRestRequestHandler requestHandler) {
        this.requestHandler = requestHandler;
    }   

}

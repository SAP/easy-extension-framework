/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.filter;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.security.ApiKeyAuthenticationToken;
import com.sap.cx.boosters.easyrest.security.EasyRestAuthenticationDetails;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyRestApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "x-api-key";

    private static final String CLIENT_ID = "client-id";

    private AuthenticationEntryPoint authenticationEntryPoint;

    private AuthenticationManager authenticationManager;

    private EasyRestRequestHandler requestHandler;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        //Retrieve the EasyRest item as query its configured AuthenticationMethod
        var easyRestModel = requestHandler.getEasyRest();

        if (easyRestModel != null && easyRestModel.getAuthenticationMethod() == AuthenticationMethod.API_KEY) {
            try {
                String clientId = request.getHeader(CLIENT_ID);

                String apiKey = request.getHeader(API_KEY_HEADER);

                if (apiKey == null) {
                    throw new AuthenticationCredentialsNotFoundException("Api Key is Required");
                }

                ApiKeyAuthenticationToken authRequest = new ApiKeyAuthenticationToken(null, clientId, apiKey);

                authRequest.setDetails(new EasyRestAuthenticationDetails(easyRestModel));

                Authentication authResult = this.authenticationManager.authenticate(authRequest);

                SecurityContextHolder.getContext().setAuthentication(authResult);

            } catch (AuthenticationException failed) {
                SecurityContextHolder.clearContext();
                this.authenticationEntryPoint.commence(request, response, failed);
                return;
            }
        }
        filterChain.doFilter(request, response);

    }

    public void setAuthenticationEntryPoint(AuthenticationEntryPoint authenticationEntryPoint) {
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    public void setAuthenticationManager(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    public void setRequestHandler(EasyRestRequestHandler requestHandler) {
        this.requestHandler = requestHandler;
    }
}

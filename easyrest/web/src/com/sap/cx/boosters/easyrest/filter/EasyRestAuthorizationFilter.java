/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.filter;

import com.google.gson.JsonObject;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.ConfigAttribute;
import org.springframework.security.access.vote.RoleVoter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public class EasyRestAuthorizationFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRestAuthorizationFilter.class);

    private static final String ROLE_PREFIX = "ROLE_%s";

    private EasyRestRequestHandler easyRestRequestHandler;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        EasyRestModel easyrest = easyRestRequestHandler.getEasyRest();
        if (easyrest.getAuthenticationMethod() != AuthenticationMethod.NONE) {
            Authentication auth = SecurityContextHolder.getContext()
                    .getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                LOG.debug("[process] Not authenticated");
                response.setContentType(easyrest.getContentTypeText());
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated.");
            } else if (!isAuthorized(auth, easyrest.getEasyRestGroup())) {
                LOG.debug("[process] No access.");
                response.setContentType(easyrest.getContentTypeText());
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "No access.");
            } else {
                super.doFilter(request, response, filterChain);
            }
        } else {
            if (null != easyrest.getEasyRestGroup() && CollectionUtils.isNotEmpty(easyrest.getEasyRestGroup().getAllowedAuthorities())) {
                // A restricted authority os configured in the group but no authentication is defined for the service. This is not allowed.
                LOG.debug("[process] No access to the easyrest '{}' as allowed authorities are defined in its easy rest group but no authentication method is defined.", easyrest.getName());
                response.setContentType(easyrest.getContentTypeText());
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "No access.");
            } else {
                super.doFilter(request, response, filterChain);
            }
        }
    }

    private boolean isAuthorized(final Authentication auth, final EasyRestGroupModel easyRestGroup) {
        if (null == easyRestGroup || CollectionUtils.isEmpty(easyRestGroup.getAllowedAuthorities())) {
            return true;
        } else {
            Set<String> allowedAuthorities = easyRestGroup.getAllowedAuthorities().stream().map(group -> String.format(ROLE_PREFIX, StringUtils.upperCase(group.getUid()))).collect(Collectors.toSet());
            return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(allowedAuthorities::contains);
        }
    }

    public void setEasyRestRequestHandler(EasyRestRequestHandler easyRestRequestHandler) {
        this.easyRestRequestHandler = easyRestRequestHandler;
    }

}

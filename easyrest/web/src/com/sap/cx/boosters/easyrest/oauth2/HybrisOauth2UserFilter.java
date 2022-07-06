/*
 * [y] hybris Platform
 *
 * Copyright (c) 2018 SAP SE or an SAP affiliate company.  All rights reserved.
 *
 * This software is the confidential and proprietary information of SAP
 * ("Confidential Information"). You shall not disclose such Confidential
 * Information and shall use it only in accordance with the terms of the
 * license agreement you entered into with SAP.
 */
package com.sap.cx.boosters.easyrest.oauth2;

import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.annotation.Resource;
import javax.servlet.Filter;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.FilterConfig;
import java.io.IOException;


/**
 * Filter sets current user by userService depending on current principal. <br>
 * This should happen only when there is a customer context. Anonymous credentials are also applicable, because special
 * 'anonymous' user is available for that purpose. Customer context is not available during client credential flow.
 */
public class HybrisOauth2UserFilter implements Filter {

    private static final Logger LOG = LoggerFactory.getLogger(HybrisOauth2UserFilter.class);

    @Resource(name = "userService")
    private UserService userService;

    @Override
    public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
            throws IOException, ServletException {
        final Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated()) {
            final UserModel userModel = userService.getUserForUID((String) auth.getPrincipal());
            userService.setCurrentUser(userModel);
        } else {
            LOG.debug("User is not authenticated via OAuth2.0");
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // Auto-generated method stub
    }

    @Override
    public void init(final FilterConfig arg0) throws ServletException {
        // Auto-generated method stub
    }

}

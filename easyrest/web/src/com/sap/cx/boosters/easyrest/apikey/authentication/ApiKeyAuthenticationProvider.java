/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.apikey.authentication;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import com.sap.cx.boosters.easyrest.service.EasyApiKeyService;
import de.hybris.platform.servicelayer.user.UserService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.List;

public class ApiKeyAuthenticationProvider implements AuthenticationProvider {

    private static final Logger LOG = LoggerFactory.getLogger(ApiKeyAuthenticationProvider.class);

    private static final String ROLE_TRUSTED_CLIENT = "ROLE_TRUSTED_CLIENT";

    private static final String ROLE_EMPLOYEE_GROUP = "ROLE_EMPLOYEEGROUP";

    private EasyApiKeyService easyApiKeyService;

    private UserService userService;

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        ApiKeyData apiKeyData = new ApiKeyData();
        if (authentication.getPrincipal() != null) {
            apiKeyData.setClient(authentication.getPrincipal().toString());
        }
        if (authentication.getCredentials() != null) {
            apiKeyData.setApiKey(authentication.getCredentials().toString());
        }

        EasyRestModel easyRest = (EasyRestModel) authentication.getDetails();

        try {
            easyApiKeyService.validateApiKey(easyRest, apiKeyData);
        } catch (Exception exception) {
            LOG.error("API key validation failed for client: {}", apiKeyData.getClient(), exception);
            throw new BadCredentialsException("Invalid API key or client credentials", exception);
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(ROLE_TRUSTED_CLIENT));
        if (userService.isAdmin(userService.getCurrentUser())) {
            authorities.add(new SimpleGrantedAuthority(ROLE_EMPLOYEE_GROUP));
        }
        return new ApiKeyAuthenticationToken(authorities, apiKeyData);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return (ApiKeyAuthenticationToken.class.isAssignableFrom(authentication));
    }

    public void setEasyApiKeyService(EasyApiKeyService easyApiKeyService) {
        this.easyApiKeyService = easyApiKeyService;
    }

    public void setUserService(UserService userService) {
        this.userService = userService;
    }
}

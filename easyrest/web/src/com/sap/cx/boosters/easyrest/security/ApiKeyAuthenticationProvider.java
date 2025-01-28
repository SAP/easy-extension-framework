/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import com.sap.cx.boosters.easyrest.service.EasyApiKeyService;
import de.hybris.platform.servicelayer.user.UserService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.List;

public class ApiKeyAuthenticationProvider implements AuthenticationProvider {

    private static final String ROLE_TRUSTED_CLIENT = "ROLE_TRUSTED_CLIENT";

    private static final String ROLE_EMPLOYEEGROUP = "ROLE_EMPLOYEEGROUP";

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

        EasyRestModel easyRest = ((EasyRestAuthenticationDetails) authentication.getDetails()).getEasyRestModel();

        try {
            easyApiKeyService.validateApiKey(easyRest, apiKeyData);
        } catch (Exception exception) {
            throw new BadCredentialsException(exception.getMessage());
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(ROLE_TRUSTED_CLIENT));
        if (userService.isAdmin(userService.getCurrentUser())) {
            authorities.add(new SimpleGrantedAuthority(ROLE_EMPLOYEEGROUP));
        }
        ApiKeyAuthenticationToken token = new ApiKeyAuthenticationToken(authorities, userService.getCurrentUser().getUid(), apiKeyData.getApiKey());
        token.setAuthenticated(true);

        return token;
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

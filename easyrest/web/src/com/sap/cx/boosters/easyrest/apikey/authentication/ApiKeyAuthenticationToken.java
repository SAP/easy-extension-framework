/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.apikey.authentication;

import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;

import java.util.Collection;
import java.util.Objects;

public class ApiKeyAuthenticationToken extends AbstractAuthenticationToken {

    private final ApiKeyData apiKeyData;

    public ApiKeyAuthenticationToken(ApiKeyData apiKeyData) {
        this(AuthorityUtils.NO_AUTHORITIES, apiKeyData);
    }

    public ApiKeyAuthenticationToken(Collection<? extends GrantedAuthority> authorities, ApiKeyData apiKeyData) {
        this(authorities, apiKeyData, false);
    }

    public ApiKeyAuthenticationToken(Collection<? extends GrantedAuthority> authorities, ApiKeyData apiKeyData, boolean authenticated) {
        super(authorities);
        this.apiKeyData = apiKeyData;
        setAuthenticated(authenticated);
    }

    @Override
    public Object getCredentials() {
        return this.apiKeyData.getApiKey();
    }

    @Override
    public Object getPrincipal() {
        return this.apiKeyData.getClient();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ApiKeyAuthenticationToken that)) return false;
        if (!super.equals(o)) return false;
        return Objects.equals(apiKeyData, that.apiKeyData);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), apiKeyData);
    }
}

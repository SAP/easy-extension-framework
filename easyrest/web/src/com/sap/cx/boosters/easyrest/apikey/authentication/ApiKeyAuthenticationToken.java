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

/**
 * Spring Security {@link org.springframework.security.core.Authentication} token carrying
 * the client ID (principal) and raw API key (credentials) extracted from request headers.
 *
 * <p>The single-argument constructor creates an unauthenticated token for use in the
 * converter before validation. The two-argument constructor is called by the provider
 * after successful validation and marks the token authenticated.
 *
 * <p>{@link #eraseCredentials()} nulls the raw key inside {@link ApiKeyData} so the
 * plaintext key does not remain in the security context after authentication. Spring's
 * {@link org.springframework.security.authentication.ProviderManager} calls this method
 * synchronously before the token enters the context.
 */
public class ApiKeyAuthenticationToken extends AbstractAuthenticationToken {

    private final ApiKeyData apiKeyData;

    /**
     * Creates an unauthenticated token. Used by {@link ApiKeyAuthenticationConverter} before
     * the token has been validated.
     */
    public ApiKeyAuthenticationToken(ApiKeyData apiKeyData) {
        this(AuthorityUtils.NO_AUTHORITIES, apiKeyData);
    }

    /**
     * Creates an authenticated token with the given authorities. Used by
     * {@link ApiKeyAuthenticationProvider} after successful validation.
     */
    public ApiKeyAuthenticationToken(Collection<? extends GrantedAuthority> authorities, ApiKeyData apiKeyData) {
        this(authorities, apiKeyData, true);
    }

    /**
     * Full constructor used for testing or when the authenticated flag must be set explicitly.
     */
    public ApiKeyAuthenticationToken(Collection<? extends GrantedAuthority> authorities, ApiKeyData apiKeyData, boolean authenticated) {
        super(authorities);
        this.apiKeyData = apiKeyData;
        setAuthenticated(authenticated);
    }

    /** Returns the raw API key. Nulled by {@link #eraseCredentials()} after authentication. */
    @Override
    public Object getCredentials() {
        return this.apiKeyData.getApiKey();
    }

    /**
     * Clears the raw API key from the token so it does not persist in the security context.
     * Called by {@link org.springframework.security.authentication.ProviderManager} after
     * the provider returns a successful token.
     */
    @Override
    public void eraseCredentials() {
        super.eraseCredentials();
        this.apiKeyData.setApiKey(null);
    }

    /** Returns the client ID. */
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

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.auth.jwt.utils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;


/**
 * JWT wrapper for Easy
 */
public class EasyJwt {
    private boolean valid;
    private String token;
    private Map<String, String> claims;
    private Date expireTime;

    /**
     * Instantiates a new Easy jwt.
     */
    public EasyJwt() {
        valid = false;
        token = "";
        claims = new HashMap<>();
    }

    /**
     * Is valid boolean.
     *
     * @return the boolean
     */
    public boolean isValid() {
        return valid;
    }

    /**
     * Sets valid.
     *
     * @param valid the valid
     */
    public void setValid(final boolean valid) {
        this.valid = valid;
    }

    /**
     * Gets token.
     *
     * @return the token
     */
    public String getToken() {
        return token;
    }

    /**
     * Sets token.
     *
     * @param token the token
     */
    public void setToken(final String token) {
        this.token = token;
    }

    /**
     * Gets claims.
     *
     * @return the claims
     */
    public Map<String, String> getClaims() {
        return claims;
    }

    /**
     * Sets claims.
     *
     * @param claims the claims
     */
    public void setClaims(final Map<String, String> claims) {
        this.claims = claims;
    }

    /**
     * Gets expire time.
     *
     * @return the expire time
     */
    public Date getExpireTime() {
        return expireTime;
    }

    /**
     * Sets expire time.
     *
     * @param expireTime the expire time
     */
    public void setExpireTime(final Date expireTime) {
        this.expireTime = expireTime;
    }
}

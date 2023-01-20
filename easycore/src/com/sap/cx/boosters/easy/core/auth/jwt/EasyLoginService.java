/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.auth.jwt;

import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;

import java.util.Map;


/**
 * A service that generates, validates and invalidates JWT tokens
 */
public interface EasyLoginService {
    /**
     * Generates a wrapper, {@code EasyJwt}, for provided string JWT
     *
     * @param jwt A valid JWT
     *
     * @return a wrapped JWT as {@code EasyJwt}
     */
    EasyJwt generateEasyJwtFromString(String jwt);

    /**
     * Generates an {@code EasyJwt} with provided claims
     *
     * @param claims a map of claims that JWT will contain
     *
     * @return an {@code EasyJwt}
     */
    EasyJwt generateEasyJwt(Map<String, String> claims);

    /**
     * Authenticates a user with provided password. If provided password is valid then generates an {@code EasyJwt} with
     * provided claims. If the provided password is not valid then returns an invalid {@code EasyJwt}
     *
     * @param username User to authenticate
     * @param password Provided user password
     * @param claims   a map of claims that JWT will contain
     *
     * @return an {@code EasyJwt} token with provided claims if password is valid, otherwise an invalid {@code EasyJwt}
     */
    EasyJwt authenticateAndGenerateJwt(String username, String password, Map<String, String> claims);


    /**
     * Adds a JWT to a blacklist
     *
     * @param jwt A valid JWT to add to the black list
     */
    void addJwtToBlacklist(String jwt);
}

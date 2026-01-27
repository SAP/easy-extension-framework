package com.sap.cx.boosters.easyrest.apikey.resources;

import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import jakarta.servlet.http.HttpServletRequest;

@FunctionalInterface
public interface ApiKeyDataResolver {

    /**
     * Resolves API key data from the given HTTP servlet request.
     *
     * @param request the HTTP servlet request
     * @return the resolved API key data, or null if not found
     */
    ApiKeyData resolve(HttpServletRequest request);
}

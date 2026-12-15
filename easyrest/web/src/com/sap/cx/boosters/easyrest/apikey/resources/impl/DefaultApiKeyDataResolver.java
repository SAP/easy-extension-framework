package com.sap.cx.boosters.easyrest.apikey.resources.impl;

import com.sap.cx.boosters.easyrest.apikey.resources.ApiKeyDataResolver;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves API key authentication data exclusively from HTTP request headers.
 *
 * <p>Query parameters and request body are intentionally not supported: they expose
 * credentials in server access logs, proxy logs, and browser history.
 *
 * <p>Both headers are subject to length bounds. Oversized values are rejected before they
 * reach any string comparison or hashing step, preventing CPU DoS via the Argon2 work
 * factor.
 */
public class DefaultApiKeyDataResolver implements ApiKeyDataResolver {

    private static final String API_KEY_HEADER = "X-API-Key";

    private static final String CLIENT_ID_HEADER = "X-Client-Id";

    // Valid keys are ~43 chars (32 bytes base64url). 128 gives headroom for format changes
    // while still bounding the input to the Argon2 hashing step.
    private static final int MAX_API_KEY_LENGTH = 128;

    // Client IDs are short identifiers. Must match the cap in ApiKeyAuthenticationProvider
    // so the resolver and the rate-limiter key space stay consistent.
    private static final int MAX_CLIENT_ID_LENGTH = 128;

    /** Delegates to {@link #resolveApiKeyDataFromHeaders}. */
    @Override
    public ApiKeyData resolve(HttpServletRequest request) {
        return resolveApiKeyDataFromHeaders(request);
    }

    /**
     * Extracts the API key and client ID from the {@code X-API-Key} and {@code X-Client-Id}
     * headers. Returns {@code null} if either header is absent, blank, or exceeds its length
     * limit.
     *
     * <p>{@link jakarta.servlet.http.HttpServletRequest#getHeader} is case-insensitive per
     * the Servlet specification — no manual case-folding is needed.
     */
    private static ApiKeyData resolveApiKeyDataFromHeaders(HttpServletRequest request) {
        String apiKey = request.getHeader(API_KEY_HEADER);
        String clientId = request.getHeader(CLIENT_ID_HEADER);
        if (apiKey == null || apiKey.isBlank() || apiKey.length() > MAX_API_KEY_LENGTH) {
            return null;
        }
        if (clientId == null || clientId.isBlank() || clientId.length() > MAX_CLIENT_ID_LENGTH) {
            return null;
        }
        var apiKeyData = new ApiKeyData();
        apiKeyData.setApiKey(apiKey);
        apiKeyData.setClient(clientId);
        return apiKeyData;
    }
}

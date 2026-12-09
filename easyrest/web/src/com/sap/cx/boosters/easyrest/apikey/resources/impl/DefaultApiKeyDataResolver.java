package com.sap.cx.boosters.easyrest.apikey.resources.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easyrest.apikey.resources.ApiKeyDataResolver;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.util.Map;

public class DefaultApiKeyDataResolver implements ApiKeyDataResolver {

    private static final String API_KEY_HEADER = "X-API-Key";

    private static final String CLIENT_ID_HEADER = "X-Client-Id";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public ApiKeyData resolve(HttpServletRequest request) {
        return resolveApiKeyData(resolveApiKeyDataFromHeaders(request), resolveApiKeyDataFromQueryParameters(request), resolveApiKeyDataFromBody(request));
    }

    private static ApiKeyData resolveApiKeyData(ApiKeyData... apiKeyDataSet) {
        if (apiKeyDataSet == null || apiKeyDataSet.length == 0) {
            return null;
        }

        ApiKeyData apiKeyData = null;
        for (ApiKeyData data : apiKeyDataSet) {
            if (apiKeyData == null) {
                apiKeyData = data;
            } else if (data != null) {
                throw new SecurityException("Found multiple api keys in the request");
            }
        }
        return apiKeyData;
    }

    private static ApiKeyData resolveApiKeyData(String apiKey, String clientId) {
        var apiKeyData = new ApiKeyData();
        apiKeyData.setApiKey(apiKey);
        apiKeyData.setClient(clientId);
        return isEmpty(apiKeyData) ? null : apiKeyData;
    }

    private static ApiKeyData resolveApiKeyDataFromHeaders(HttpServletRequest request) {
        return resolveApiKeyData(getHeaderIgnoreCase(request, API_KEY_HEADER), getHeaderIgnoreCase(request, CLIENT_ID_HEADER));
    }

    private static ApiKeyData resolveApiKeyDataFromQueryParameters(HttpServletRequest request) {
        return resolveApiKeyData(getQueryParameterIgnoreCase(request, API_KEY_HEADER), getQueryParameterIgnoreCase(request, CLIENT_ID_HEADER));

    }

    /**
     * Fetches query parameter in a case-insensitive way.
     */
    private static String getQueryParameterIgnoreCase(HttpServletRequest request, String parameter) {
        return request.getParameter(parameter) != null ? request.getParameter(parameter) : request.getParameter(parameter.toLowerCase());
    }

    /**
     * Fetches header in a case-insensitive way.
     */
    private static String getHeaderIgnoreCase(HttpServletRequest request, String headerName) {
        return request.getHeader(headerName) != null ? request.getHeader(headerName) : request.getHeader(headerName.toLowerCase());
    }

    private static ApiKeyData resolveApiKeyDataFromBody(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            return null;
        }

        try {
            if (contentType.startsWith("application/x-www-form-urlencoded")) {
                // parameters already parsed by request.getParameter()
                var apiKeyData = new ApiKeyData();
                apiKeyData.setApiKey(request.getParameter(API_KEY_HEADER));
                apiKeyData.setClient(request.getParameter(CLIENT_ID_HEADER));
                return isEmpty(apiKeyData) ? null : apiKeyData;
            }
            if (contentType.startsWith("application/json")) {
                Map<String, Object> body = OBJECT_MAPPER.readValue(request.getInputStream(), new TypeReference<>() {
                });

                return resolveApiKeyData(getIgnoreCase(body, API_KEY_HEADER), getIgnoreCase(body, CLIENT_ID_HEADER));
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse request body for API key", e);
        }

        return null;
    }

    private static String getIgnoreCase(Map<String, Object> map, String key) {
        if (map.containsKey(key)) {
            return String.valueOf(map.get(key));
        }
        if (map.containsKey(key.toLowerCase())) {
            return String.valueOf(map.get(key.toLowerCase()));
        }
        return null;
    }

    private static boolean isEmpty(ApiKeyData data) {
        return data.getApiKey() == null || data.getApiKey().isBlank();
    }
}

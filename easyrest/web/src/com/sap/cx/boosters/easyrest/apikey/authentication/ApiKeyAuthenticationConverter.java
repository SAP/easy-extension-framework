package com.sap.cx.boosters.easyrest.apikey.authentication;

import com.sap.cx.boosters.easyrest.apikey.resources.ApiKeyDataResolver;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.authentication.AuthenticationConverter;

public class ApiKeyAuthenticationConverter implements AuthenticationConverter {

    private final EasyRestRequestHandler requestHandler;

    private final ApiKeyDataResolver apiKeyDataResolver;

    public ApiKeyAuthenticationConverter(EasyRestRequestHandler requestHandler, ApiKeyDataResolver apiKeyDataResolver) {
        this.requestHandler = requestHandler;
        this.apiKeyDataResolver = apiKeyDataResolver;
    }

    @Override
    public ApiKeyAuthenticationToken convert(HttpServletRequest request) {
        var easyRest = requestHandler.getEasyRest();
        if (easyRest != null && easyRest.getAuthenticationMethod() == AuthenticationMethod.API_KEY) {
            var apiKeyData = apiKeyDataResolver.resolve(request);
            if (apiKeyData == null || apiKeyData.getApiKey() == null || apiKeyData.getApiKey().isBlank()) {
                throw new BadCredentialsException("Api Key is required.");
            } else {
                var authentication = new ApiKeyAuthenticationToken(apiKeyData);
                authentication.setDetails(easyRest);
                return authentication;
            }
        }
        return null;
    }
}

package com.sap.cx.boosters.easyrest.apikey.authentication;

import com.sap.cx.boosters.easyrest.apikey.resources.ApiKeyDataResolver;
import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.authentication.AuthenticationConverter;

/**
 * Spring Security {@link AuthenticationConverter} that constructs an
 * {@link ApiKeyAuthenticationToken} from an incoming HTTP request.
 *
 * <p>Returns {@code null} when the endpoint is not configured for
 * {@link AuthenticationMethod#API_KEY}, signalling to the filter chain that this converter
 * does not apply and the next converter (if any) should be tried.
 *
 * <p>Throws {@link BadCredentialsException} when the endpoint requires API key
 * authentication but no valid key is present in the request headers, so the filter can
 * return a 401 immediately without passing an incomplete token to the provider.
 */
public class ApiKeyAuthenticationConverter implements AuthenticationConverter {

    private final EasyRestRequestHandler requestHandler;

    private final ApiKeyDataResolver apiKeyDataResolver;

    /**
     * @param requestHandler   provides the resolved {@link com.sap.cx.boosters.easyrest.model.EasyRestModel}
     *                         for the current request
     * @param apiKeyDataResolver extracts client ID and API key from request headers
     */
    public ApiKeyAuthenticationConverter(EasyRestRequestHandler requestHandler, ApiKeyDataResolver apiKeyDataResolver) {
        this.requestHandler = requestHandler;
        this.apiKeyDataResolver = apiKeyDataResolver;
    }

    /**
     * Converts the request into an unauthenticated {@link ApiKeyAuthenticationToken}, or
     * returns {@code null} if the endpoint does not use API key authentication.
     *
     * @throws BadCredentialsException if the endpoint requires an API key but the request
     *                                 carries none (or a blank one)
     */
    @Override
    public ApiKeyAuthenticationToken convert(HttpServletRequest request) {
        var easyRest = requestHandler.getEasyRest();
        if (easyRest != null && easyRest.getAuthenticationMethod() == AuthenticationMethod.API_KEY) {
            var apiKeyData = apiKeyDataResolver.resolve(request);
            if (apiKeyData == null || apiKeyData.getApiKey() == null || apiKeyData.getApiKey().isBlank()) {
                throw new BadCredentialsException("Api Key is required.");
            }
            var authentication = new ApiKeyAuthenticationToken(apiKeyData);
            authentication.setDetails(easyRest);
            return authentication;
        }
        return null;
    }
}

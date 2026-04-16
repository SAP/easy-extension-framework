package com.sap.cx.boosters.easyrest.requestmatcher;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.List;

public class EasyAuthenticationMethodBasedRequestMatcher implements RequestMatcher {

    private final List<AuthenticationMethod> authenticationMethods;

    private final EasyRestRequestHandler requestHandler;

    public EasyAuthenticationMethodBasedRequestMatcher(EasyRestRequestHandler requestHandler, AuthenticationMethod authenticationMethod) {
        this.requestHandler = requestHandler;
        this.authenticationMethods = List.of(authenticationMethod);
    }

    public EasyAuthenticationMethodBasedRequestMatcher(EasyRestRequestHandler requestHandler, List<AuthenticationMethod> authenticationMethods) {
        this.requestHandler = requestHandler;
        this.authenticationMethods = authenticationMethods;
    }

    @Override
    public boolean matches(HttpServletRequest request) {
        var easyRest = requestHandler.getEasyRest();

        return easyRest != null && authenticationMethods.contains(easyRest.getAuthenticationMethod());
    }
}

package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.session.SessionService;
import org.springframework.security.oauth2.provider.authentication.OAuth2AuthenticationProcessingFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import java.io.IOException;

public class EasyrestOauthAuthenticationFilter extends OAuth2AuthenticationProcessingFilter {

    private SessionService sessionService;

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException,
            ServletException {

        //retrieve the EasyRest item as query its configured AuthenticationMethod
        EasyRestModel easyRestModel = sessionService.getAttribute("easyrestItem");

        if(easyRestModel != null && easyRestModel.getAuthenticationMethod().equals(AuthenticationMethod.OAUTH)) {
            super.doFilter(req, res, chain);
        } else {
            chain.doFilter(req,res);
        }

    }

    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }
}

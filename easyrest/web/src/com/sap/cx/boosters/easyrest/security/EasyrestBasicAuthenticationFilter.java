package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.session.SessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Required;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationConverter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyrestBasicAuthenticationFilter extends BasicAuthenticationFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyrestBasicAuthenticationFilter.class);
    private SessionService sessionService;

    public EasyrestBasicAuthenticationFilter(AuthenticationManager authenticationManager, AuthenticationEntryPoint authenticationEntryPoint) {
        super(authenticationManager, authenticationEntryPoint);
    }


    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        try {

            //retrieve the EasyRest item as query its configured AuthenticationMethod
            EasyRestModel easyRestModel = sessionService.getAttribute("easyrestItem");

            if (easyRestModel != null && easyRestModel.getAuthenticationMethod().equals(AuthenticationMethod.BASIC_AUTH)) {
                //if BasicAuth Header is not found, then it should throw exception and fail the authentication
                UsernamePasswordAuthenticationToken authRequest = new BasicAuthenticationConverter().convert(request);
                if (authRequest == null) {
                    throw new AuthenticationCredentialsNotFoundException("Basic Auth Required");
                }

                super.doFilterInternal(request, response, chain);
            } else {
                chain.doFilter(request, response);
            }
        } catch (AuthenticationException failed) {
            SecurityContextHolder.clearContext();
            LOG.debug("Authentication request for failed: " + failed);
            this.onUnsuccessfulAuthentication(request, response, failed);
            getAuthenticationEntryPoint().commence(request, response, failed);
            return;
        }
    }

    @Required
    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }

}

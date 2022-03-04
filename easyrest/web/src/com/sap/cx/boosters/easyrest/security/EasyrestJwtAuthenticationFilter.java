package com.sap.cx.boosters.easyrest.security;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.service.EasyRestService;
import de.hybris.platform.servicelayer.session.SessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationConverter;
import org.springframework.util.Assert;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyrestJwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(EasyrestJwtAuthenticationFilter.class);
    private EasyRestService easyRestService;
    private BasicAuthenticationConverter basicAuthenticationConverter = new BasicAuthenticationConverter();
    private JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
    private AuthenticationEntryPoint authenticationEntryPoint;
    private AuthenticationManager authenticationManager;
    private SessionService sessionService;


    public void afterPropertiesSet() {
        Assert.notNull(this.authenticationManager, "An AuthenticationManager is required");
        Assert.notNull(this.authenticationEntryPoint, "An AuthenticationEntryPoint is required");
        Assert.notNull(this.sessionService, "An SessionService is required");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, FilterChain filterChain) throws ServletException, IOException {

        //retrieve the EasyRest item as query its configured AuthenticationMethod
        EasyRestModel easyRestModel = sessionService.getAttribute("easyrestItem");

        if(easyRestModel != null && easyRestModel.getAuthenticationMethod().equals(AuthenticationMethod.JWT)) {
            try {
                JwtAuthenticationToken authRequest = this.jwtAuthenticationConverter.convert(httpServletRequest);
                if (authRequest == null) {
                    //Should throw Authentication Exception here.
                    throw new AuthenticationCredentialsNotFoundException("JWT Token Required");
                }

                authRequest.setDetails(new EasyrestAuthenticationDetails(easyRestModel));
                LOG.debug("JWT Authorization header found for user '" + authRequest.getDetails() + "'");

                Authentication authResult = this.authenticationManager.authenticate(authRequest);

                LOG.debug("Authentication success: " + authResult);

                SecurityContextHolder.getContext().setAuthentication(authResult);
                this.onSuccessfulAuthentication(httpServletRequest, httpServletResponse, authResult);

            } catch (AuthenticationException failed) {
                SecurityContextHolder.clearContext();
                LOG.debug("Authentication request for failed: " + failed);
                this.onUnsuccessfulAuthentication(httpServletRequest, httpServletResponse, failed);
                this.authenticationEntryPoint.commence(httpServletRequest, httpServletResponse, failed);
                return;
            }
        }
        filterChain.doFilter(httpServletRequest, httpServletResponse);
    }

    protected void onSuccessfulAuthentication(HttpServletRequest request,
                                              HttpServletResponse response, Authentication authResult) throws IOException {
    }

    protected void onUnsuccessfulAuthentication(HttpServletRequest request,
                                                HttpServletResponse response, AuthenticationException failed) throws IOException {
    }

    public EasyRestService getEasyRestService() {
        return easyRestService;
    }

    public void setEasyRestService(EasyRestService easyRestService) {
        this.easyRestService = easyRestService;
    }

    public AuthenticationManager getAuthenticationManager() {
        return authenticationManager;
    }

    public void setAuthenticationManager(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    public AuthenticationEntryPoint getAuthenticationEntryPoint() {
        return authenticationEntryPoint;
    }

    public void setAuthenticationEntryPoint(AuthenticationEntryPoint authenticationEntryPoint) {
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    public void setSessionService(SessionService sessionService) {
        this.sessionService = sessionService;
    }
}

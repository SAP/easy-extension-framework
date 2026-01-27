package com.sap.cx.boosters.easy.easybackoffice.web.authentication;

import com.hybris.cockpitng.util.web.authorization.BackofficeAuthenticationFailureHandler;
import de.hybris.platform.servicelayer.session.SessionService;
import org.springframework.security.core.AuthenticationException;

import jakarta.annotation.Resource;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyBackofficeAuthenticationFailureHandler extends BackofficeAuthenticationFailureHandler {

    @Resource
    private SessionService sessionService;

    @Override
    public void onAuthenticationFailure(final HttpServletRequest httpServletRequest, final HttpServletResponse httpServletResponse,
                                        final AuthenticationException e) throws IOException, ServletException
    {

        // Delete JWT Token for the logged in backoffice user
        final Cookie cookie = new Cookie("jwtToken-backoffice", "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        httpServletResponse.addCookie(cookie);

        // Until samsung.com domain hosts are added, will have to rely on storing the jwt token in the session context
        sessionService.removeAttribute("jwtToken-backoffice");

        super.onAuthenticationFailure(httpServletRequest, httpServletResponse, e);
    }
}

package com.sap.cx.boosters.easy.easyspabackoffice.web.authentication;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SimpleUrlLogoutSuccessHandler;

import javax.annotation.Resource;
import javax.servlet.ServletException;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyBackofficeLogoutSuccessHandler extends SimpleUrlLogoutSuccessHandler {

    @Resource
    private ConfigurationService configurationService;

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response,
                                Authentication authentication) throws IOException, ServletException {

        // Delete the JWT Token cookie
        final Cookie cookie = new Cookie("jwtToken-backoffice", "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        response.addCookie(cookie);

        super.handle(request, response, authentication);
    }

    @Override
    protected String determineTargetUrl(final HttpServletRequest request, final HttpServletResponse response)
    {
        return configurationService.getConfiguration().getString("backoffice.success.logout.url");
    }
}

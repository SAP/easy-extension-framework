package com.sap.cx.boosters.easy.easybackoffice.web.authentication;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.session.SessionService;

import java.io.IOException;

import javax.annotation.Resource;
import javax.servlet.ServletException;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SimpleUrlLogoutSuccessHandler;

import com.sap.cx.boosters.easy.core.service.EasyLoginService;


public class EasyBackofficeLogoutSuccessHandler extends SimpleUrlLogoutSuccessHandler {

    @Resource
    private ConfigurationService configurationService;

	 @Resource
	 private SessionService sessionService;

	 @Resource
	 private EasyLoginService easyLoginService;

    @Override
    public void onLogoutSuccess(final HttpServletRequest request, final HttpServletResponse response,
                                final Authentication authentication) throws IOException, ServletException {

        // Delete the JWT Token cookie
        final Cookie cookie = new Cookie("jwtToken-backoffice", "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        response.addCookie(cookie);

		  final String token = sessionService.getAttribute("jwtToken-backoffice");
		  easyLoginService.addJwtToBlacklist(token);
		  sessionService.removeAttribute("jwtToken-backoffice");

        super.handle(request, response, authentication);
    }

    @Override
    protected String determineTargetUrl(final HttpServletRequest request, final HttpServletResponse response)
    {
        return configurationService.getConfiguration().getString("backoffice.success.logout.url");
    }
}

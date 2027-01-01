/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.web.authentication;

import de.hybris.platform.catalog.model.CatalogVersionModel;
import de.hybris.platform.core.PK;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.user.UserService;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.annotation.Resource;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

import com.google.gson.Gson;
import com.hybris.cockpitng.util.web.authorization.ResetConfigurationAuthenticationSuccessHandler;
import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;

/**
 * The type Easy backoffice reset configuration authentication success handler.
 */
public class EasyBackofficeResetConfigurationAuthenticationSuccessHandler extends ResetConfigurationAuthenticationSuccessHandler {

    private static final Logger LOG = LoggerFactory.getLogger(EasyBackofficeResetConfigurationAuthenticationSuccessHandler.class);

    @Resource
    private SessionService sessionService;

    @Resource
    private UserService userService;

	 @Resource
	 private EasyLoginService easyLoginService;

    private DefaultCookieSerializer jwtCookieSerializer;


    @Override
    public void onAuthenticationSuccess(final HttpServletRequest request, final HttpServletResponse response, final Authentication authentication) throws ServletException, IOException {
        // Create a JWT for the logged in backoffice user
        final EasyJwt jwt = easyLoginService.generateEasyJwt(getUserClaims());
        if (jwt.isValid()) {
            LOG.debug("JWT created for backoffice user, setting cookie.");
            jwtCookieSerializer.writeCookieValue(new CookieSerializer.CookieValue(request, response, jwt.getToken()));
            LOG.debug("JWT cookie set successfully.");
        }

        // Unless same domains are used and cookies can be shared, will have to rely on storing the jwt token in the session context
        sessionService.setAttribute("jwtToken-backoffice", jwt.getToken());

        super.onAuthenticationSuccess(request, response, authentication);
    }

    /**
     * Gets user claims.
     *
     * @return the user claims
     */
	 protected Map<String, String> getUserClaims()
	 {
		 final Map<String, String> claims = new HashMap<>();

		 claims.put("uid", userService.getCurrentUser().getUid());
		 final Collection<CatalogVersionModel> catalogVersions = sessionService.getAttribute("catalogversions");
		 if (CollectionUtils.isNotEmpty(catalogVersions))
		 {
			 claims.put("catalogversions", new Gson().toJson(catalogVersions.stream().map(CatalogVersionModel::getPk)
					 .map(PK::getLongValueAsString).collect(Collectors.toSet())));
		 }
		 return claims;
    }

    /**
     * Gets jwt cookie serializer.
     *
     * @return the jwt cookie serializer
     */
    public DefaultCookieSerializer getJwtCookieSerializer() {
        return jwtCookieSerializer;
    }

    /**
     * Sets jwt cookie serializer.
     *
     * @param jwtCookieSerializer the jwt cookie serializer
     */
    public void setJwtCookieSerializer(final DefaultCookieSerializer jwtCookieSerializer) {
        this.jwtCookieSerializer = jwtCookieSerializer;
    }
}

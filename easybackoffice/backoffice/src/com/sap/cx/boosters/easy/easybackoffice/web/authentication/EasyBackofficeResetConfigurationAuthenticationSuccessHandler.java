/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.web.authentication;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.hybris.cockpitng.util.web.authorization.ResetConfigurationAuthenticationSuccessHandler;
import com.sap.cx.boosters.easy.easybackoffice.jwt.PemUtils;
import de.hybris.platform.catalog.model.CatalogVersionModel;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.security.core.Authentication;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

import javax.annotation.Resource;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The type Easy backoffice reset configuration authentication success handler.
 */
public class EasyBackofficeResetConfigurationAuthenticationSuccessHandler extends ResetConfigurationAuthenticationSuccessHandler {

    private static final Logger LOG = Logger.getLogger(EasyBackofficeResetConfigurationAuthenticationSuccessHandler.class);

    @Resource
    private SessionService sessionService;

    @Resource
    private UserService userService;

    @Resource
    private ConfigurationService configurationService;

    private DefaultCookieSerializer jwtCookieSerializer;


    @Override
    public void onAuthenticationSuccess(final HttpServletRequest request, final HttpServletResponse response, final Authentication authentication) throws ServletException, IOException {
        // Create JWT Token for the logged in backoffice user
        String jwtToken = createBackofficeToken();
        LOG.info("Jwt Token Created ");
        LOG.info("Before Setting Cookie");
        jwtCookieSerializer.writeCookieValue(new CookieSerializer.CookieValue(request, response,
                jwtToken));
        LOG.info("After Setting Cookie");

        // Unless same domains are used and cookies can be shared, will have to rely on storing the jwt token in the session context
        sessionService.setAttribute("jwtToken-backoffice", jwtToken);

        super.onAuthenticationSuccess(request, response, authentication);
    }

    private String createBackofficeToken() {
        final var configuration = configurationService.getConfiguration();
        final var privateKeyPath = configuration.getString("easy.backoffice.jwt.private.key", StringUtils.EMPTY);
        final var publicKeyPath = configuration.getString("easy.backoffice.jwt.public.key", StringUtils.EMPTY);
        final var algorithm = configuration.getString("easy.core.jwt.algorithm", "RSA");
        final var expirySeconds = configuration.getInt("easy.backoffice.jwt.token.expiry", 86400);

        try {
            final var priKey = PemUtils.readPrivateKeyFromFile(privateKeyPath, algorithm);
            final var pubKey = PemUtils.readPublicKeyFromFile(publicKeyPath, algorithm);
            if (priKey != null && pubKey != null) {
                final var rsa512 = Algorithm.RSA512((RSAPublicKey) pubKey, (RSAPrivateKey) priKey);
                final var builder = JWT.create().withIssuer("easy");
                for (final Map.Entry<String, String> claim : getUserClaims((EmployeeModel) userService.getCurrentUser()).entrySet()) {
                    builder.withClaim(claim.getKey(), claim.getValue());
                }
                builder.withIssuedAt(Calendar.getInstance().getTime());
                final var now = new Date();
                final var c = Calendar.getInstance();
                c.setTime(now);
                c.add(Calendar.SECOND, expirySeconds);
                builder.withExpiresAt(c.getTime());

                return builder.sign(rsa512);
            }
        } catch (final JWTCreationException | IOException exception) {
            LOG.error("Invalid Signing configuration / Couldn't convert Claims.", exception);
        }
        return null;
    }

    /**
     * Gets user claims.
     *
     * @param employeeModel the employee model
     *
     * @return the user claims
     */
    protected Map<String, String> getUserClaims(final EmployeeModel employeeModel) {
        final Map<String, String> claims = new HashMap<>();

        claims.put("uid", employeeModel.getUid());
        Collection<CatalogVersionModel> catalogVersions = sessionService.getAttribute("catalogversions");
        if(CollectionUtils.isNotEmpty(catalogVersions)) {
            claims.put("catalogversions",
                    new Gson().toJson(catalogVersions.stream().map(CatalogVersionModel::getPk).map(PK::getLongValueAsString).collect(Collectors.toSet())));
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

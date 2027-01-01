/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.auth.jwt.impl;

import com.sap.cx.boosters.easy.core.auth.jwt.utils.EasyJwt;
import com.sap.cx.boosters.easy.core.auth.jwt.utils.impl.JwtUtils;
import com.sap.cx.boosters.easy.core.model.EasyJwtBlackListModel;
import com.sap.cx.boosters.easy.core.auth.jwt.EasyLoginService;
import de.hybris.platform.core.GenericCondition;
import de.hybris.platform.core.GenericQuery;
import de.hybris.platform.core.GenericSearchField;
import de.hybris.platform.core.Operator;
import de.hybris.platform.genericsearch.GenericSearchService;
import de.hybris.platform.jalo.user.User;
import de.hybris.platform.jalo.user.UserManager;
import de.hybris.platform.persistence.security.EJBPasswordEncoderNotFoundException;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.configuration2.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;


/**
 * The Login Service implementation to support login based on JWT token. This also takes care of blacklisting of JWT
 * token.
 */
public class DefaultEasyLoginService implements EasyLoginService {

    /** The Logger constant for {@link DefaultEasyLoginService} */
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyLoginService.class);

    /**  The string constant holding the key for JWT token private key path configuration */
    private static final String CONFIGURATION_JWT_PRIVATEKEYPATH = "easycore.jwt.private.key";

    /**  The string constant holding the key for JWT token public key path configuration */
    private static final String CONFIGURATION_JWT_PUBLICKEYPATH = "easycore.jwt.public.key";

    /**  The string constant holding the key for JWT token algorithm configuration */
    private static final String CONFIGURATION_JWT_ALGORITHM = "easycore.jwt.algorithm";

    /**  The string constant holding the key for JWT token expiry configuration */
    private static final String CONFIGURATION_JWT_EXPIRY = "easycore.jwt.token.expiry";

    /**  The string constant holding the configuration property that allows the key of the framework */
    private static final String CONFIGURATION_JWT_SHIPPED_KEY_ALLOWED = "easycore.jwt.shipped.key.allowed";

    /**  The string constant holding JWT token issuer name */
    private static final String JWT_ISSUER = "easy";

    /**  The string constant holding default JWY algorithm */
    private static final String DEFAULT_JWT_ALGORITHM = "RSA";

    /**  The integer constant holding the default expiry for JWT token */
    private static final int DEFAULT_JWT_EXPIRY = 86400;

    /**  One message for each server is enough, because tokens come with many requests */
    private final AtomicBoolean refusedKeyLogged = new AtomicBoolean();

    /**  The instance of {@link UserService} */
    private UserService userService;

    /**  The instance of {@link ModelService} */
    private ModelService modelService;

    /**  The instance of {@link UserManager} */
    private UserManager userManager;

    /**  The instance of {@link ConfigurationService} */
    private ConfigurationService configurationService;

    /**  The instance of {@link GenericSearchService} */
    private GenericSearchService genericSearchService;

    @Override
    public EasyJwt generateEasyJwtFromString(final String jwt) {
        final Configuration configuration = configurationService.getConfiguration();
        final String publicKeyPath = configuration.getString(CONFIGURATION_JWT_PUBLICKEYPATH, StringUtils.EMPTY);
        final String algorithm = configuration.getString(CONFIGURATION_JWT_ALGORITHM, DEFAULT_JWT_ALGORITHM);

        if (isKeyRefused(publicKeyPath, algorithm)) {
            final EasyJwt refused = new EasyJwt();
            refused.setToken(jwt);
            return refused;
        }

        final EasyJwt easyJwt = JwtUtils.generateEasyJwt(jwt, publicKeyPath, algorithm, JWT_ISSUER);

        // Check if token is blacklisted
        final GenericQuery query = new GenericQuery(EasyJwtBlackListModel._TYPECODE);
        final GenericSearchField tokenField = new GenericSearchField(EasyJwtBlackListModel._TYPECODE, EasyJwtBlackListModel.TOKEN);
        final GenericCondition condition = GenericCondition.createConditionForValueComparison(tokenField, Operator.EQUAL,
                easyJwt.getToken());
        query.addCondition(condition);
        final List<EasyJwtBlackListModel> blackListResult = genericSearchService.<EasyJwtBlackListModel>search(query).getResult();
        if (!blackListResult.isEmpty()) {
            easyJwt.setValid(false);
        }

        return easyJwt;
    }

    @Override
    public EasyJwt generateEasyJwt(final Map<String, String> claims) {
        final Configuration configuration = configurationService.getConfiguration();
        final String privateKeyPath = configuration.getString(CONFIGURATION_JWT_PRIVATEKEYPATH, StringUtils.EMPTY);
        final String publicKeyPath = configuration.getString(CONFIGURATION_JWT_PUBLICKEYPATH, StringUtils.EMPTY);
        final String algorithm = configuration.getString(CONFIGURATION_JWT_ALGORITHM, DEFAULT_JWT_ALGORITHM);
        final int expirySeconds = configuration.getInt(CONFIGURATION_JWT_EXPIRY, DEFAULT_JWT_EXPIRY);

        if (isKeyRefused(publicKeyPath, algorithm)) {
            return new EasyJwt();
        }

        return JwtUtils.generateEasyJwt(privateKeyPath, publicKeyPath, algorithm, JWT_ISSUER, expirySeconds, claims);
    }

    @Override
    public EasyJwt authenticateAndGenerateJwt(final String username, final String password, final Map<String, String> claims) {
        EasyJwt jwt = new EasyJwt();

        final User user = modelService.getSource(userService.getUserForUID(username));
        try {
            if (userManager.checkPassword(user, password)) {
                // Ensure the uid claim is always present so JwtAuthenticationProvider can resolve the user.
                // If the caller did not include it, fall back to the authenticated username.
                final Map<String, String> effectiveClaims = new HashMap<>(claims);
                effectiveClaims.putIfAbsent("uid", username);
                jwt = generateEasyJwt(effectiveClaims);
            }
        } catch (final EJBPasswordEncoderNotFoundException exception) {
            LOG.error("Unknown password encoder", exception);
        }

        return jwt;
    }

    @Override
    public void addJwtToBlacklist(final String jwt) {
        final EasyJwt easyJwt = generateEasyJwtFromString(jwt);
        if (easyJwt.isValid()) {
            final EasyJwtBlackListModel easyJwtBlacklist = modelService.create(EasyJwtBlackListModel.class);
            easyJwtBlacklist.setToken(easyJwt.getToken());
            easyJwtBlacklist.setExpiryDate(easyJwt.getExpireTime());
            modelService.save(easyJwtBlacklist);
        }
    }

    /**
     * The key that comes with the framework is only for local development, because everybody can sign a token with it.
     */
    private boolean isKeyRefused(final String publicKeyPath, final String algorithm) {
        if (configurationService.getConfiguration().getBoolean(CONFIGURATION_JWT_SHIPPED_KEY_ALLOWED, false)
                || !JwtUtils.isShippedKey(publicKeyPath, algorithm)) {
            return false;
        }
        if (!refusedKeyLogged.getAndSet(true)) {
            LOG.warn("No JSON Web Tokens are made or accepted, because '{}' and '{}' name the key that comes with the framework. Set a key of your own, see the documentation of Easy REST.",
                    CONFIGURATION_JWT_PRIVATEKEYPATH, CONFIGURATION_JWT_PUBLICKEYPATH);
        }
        return true;
    }

    /**
     * Sets user service.
     *
     * @param userService the user service
     */
    public void setUserService(final UserService userService) {
        this.userService = userService;
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets user manager.
     *
     * @param userManager the user manager
     */
    public void setUserManager(final UserManager userManager) {
        this.userManager = userManager;
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets generic search service.
     *
     * @param genericSearchService the generic search service
     */
    public void setGenericSearchService(final GenericSearchService genericSearchService) {
        this.genericSearchService = genericSearchService;
    }
}

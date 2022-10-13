/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.service.impl;

import de.hybris.platform.jalo.user.User;
import de.hybris.platform.jalo.user.UserManager;
import de.hybris.platform.persistence.security.EJBPasswordEncoderNotFoundException;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;

import java.util.Map;

import org.apache.commons.configuration.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.easytype.utils.impl.PemUtils;
import com.sap.cx.boosters.easy.core.service.EasyLoginService;


public class DefaultEasyLoginService implements EasyLoginService
{
	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyLoginService.class);

	private static final String CONFIGURATION_JWT_PRIVATEKEYPATH = "easycore.jwt.private.key";
	private static final String CONFIGURATION_JWT_PUBLICKEYPATH = "easycore.jwt.public.key";
	private static final String CONFIGURATION_JWT_ALGORITHM = "easycore.jwt.algorithm";
	private static final String CONFIGURATION_JWT_EXPIRY = "easycore.jwt.token.expiry";
	private static final String JWT_ISSUER = "easy";
	private static final String DEFAULT_JWT_ALGORITHM = "RSA";
	private static final int DEFAULT_JWT_EXPIRY = 86400;

	private UserService userService;
	private ModelService modelService;
	private UserManager userManager;
	private ConfigurationService configurationService;

	@Override
	public String jwtCreateToken(final Map<String, String> claims)
	{
		final Configuration configuration = configurationService.getConfiguration();
		final String privateKeyPath = configuration.getString(CONFIGURATION_JWT_PRIVATEKEYPATH, StringUtils.EMPTY);
		final String publicKeyPath = configuration.getString(CONFIGURATION_JWT_PUBLICKEYPATH, StringUtils.EMPTY);
		final String algorithm = configuration.getString(CONFIGURATION_JWT_ALGORITHM, DEFAULT_JWT_ALGORITHM);
		final int expirySeconds = configuration.getInt(CONFIGURATION_JWT_EXPIRY, DEFAULT_JWT_EXPIRY);

		return PemUtils.generateJwtToken(privateKeyPath, publicKeyPath, algorithm, JWT_ISSUER, expirySeconds, claims);
	}

	@Override
	public String jwtAuthentication(final String username, final String password, final Map<String, String> claims)
	{
		String jwt = null;
		final User user = modelService.getSource(userService.getUserForUID(username));
		try
		{
			if (userManager.checkPassword(user, password))
			{
				jwt = jwtCreateToken(claims);
			}
		}
		catch (final EJBPasswordEncoderNotFoundException e)
		{
			LOG.error("Unknown password encoder", e);
		}

		return jwt;
	}

	@Override
	public boolean jwtValidate(final String jwt, final Map<String, String> claims)
	{
		final Configuration configuration = configurationService.getConfiguration();
		final String publicKeyPath = configuration.getString(CONFIGURATION_JWT_PUBLICKEYPATH, StringUtils.EMPTY);
		final String algorithm = configuration.getString(CONFIGURATION_JWT_ALGORITHM, DEFAULT_JWT_ALGORITHM);

		return PemUtils.validateJwtToken(jwt, publicKeyPath, algorithm, JWT_ISSUER, claims);
	}

	public void setUserService(final UserService userService)
	{
		this.userService = userService;
	}

	public void setModelService(final ModelService modelService)
	{
		this.modelService = modelService;
	}

	public void setUserManager(final UserManager userManager)
	{
		this.userManager = userManager;
	}

	public void setConfigurationService(final ConfigurationService configurationService)
	{
		this.configurationService = configurationService;
	}
}

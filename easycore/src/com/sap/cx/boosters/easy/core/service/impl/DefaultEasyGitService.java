/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.apache.commons.configuration.Configuration;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
import org.eclipse.jgit.errors.RepositoryNotFoundException;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.URIish;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.service.EasyGitService;


public class DefaultEasyGitService implements EasyGitService
{
	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyGitService.class);


	private static final String EASY_EXTENSIONS_SUB_DIR = "easy_extensions";

	private ConfigurationService configurationService;

	@Override
	public GIT_STATUS pullRepo(final String destFolder, final String secret) throws Exception
	{
		final Configuration c = configurationService.getConfiguration();
		final String repoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String repoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, "");
		final String userId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, "");
		// fallback to configuration. if secret is null (case for EasyExecuteOnStartup), then try to fetch it from configuration.
		final String currSecret = Optional.ofNullable(secret)
				.orElse(c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, null));



		if (repoURL == null)
		{
			return GIT_STATUS.INVALID_URL;
		}

		final boolean setSecret = StringUtils.isNotBlank(userId) || StringUtils.isNotBlank(currSecret);

		return pullRepo(repoURL, repoBranch, destFolder, userId, currSecret, setSecret);
	}

	@Override
	public GIT_STATUS pullRepo(final String repoURL, final String repoBranch, final String destFolder, final String userId,
			final String secret, final Boolean creds) throws Exception
	{
		String myRepoBranch = null;
		UsernamePasswordCredentialsProvider authentication = null;

		if (StringUtils.isNotBlank(repoBranch))
		{
			myRepoBranch = repoBranch;
		}
		// create authentication for cloning
		if (creds)
		{
			if (StringUtils.isBlank(userId) && StringUtils.isNotBlank(secret))
			{
				// case for GitHub just authentication token
				authentication = new UsernamePasswordCredentialsProvider(secret, "");
			}
			else
			{
				authentication = new UsernamePasswordCredentialsProvider(userId, secret);

			}
		}

		final Git git = getRepo(repoURL, destFolder);
		if (git != null)
		{
			git.checkout().setName(myRepoBranch).call();
		}
		else
		{
			final File directory = new File(destFolder);
			FileUtils.deleteDirectory(directory);

			try
			{
				Git.cloneRepository().setURI(repoURL).setBranch(myRepoBranch).setDirectory(directory)
						.setCredentialsProvider(authentication).call();
			}
			catch (final InvalidRemoteException ire)
			{
				return GIT_STATUS.INVALID_URL;
			}
			catch (final TransportException te)
			{
				if (te.getMessage().contains("cannot open git-upload-pack"))
				{
					return GIT_STATUS.INVALID_URL;
				}
				if (te.getMessage().contains("Authentication is required"))
				{
					return GIT_STATUS.AUTHENTICATION_REQUIRED;
				}
				if (te.getMessage().contains("not found in upstream"))
				{
					return GIT_STATUS.BRANCH_NOT_FOUND;
				}
				if (te.getMessage().contains("not authorized"))
				{
					return GIT_STATUS.NOT_AUTHORIZED;
				}
				else
				{
					throw te;
				}
			}
		}
		return GIT_STATUS.DONE;
	}

	public Git getRepo(final String repoURL, final String destFolder) throws IOException, GitAPIException
	{
		Git git = null;
		try
		{
			final File directory = new File(destFolder);
			git = Git.open(directory);
		}
		catch (final RepositoryNotFoundException e)
		{
			return null;
		}

		final Repository repo = git.getRepository();

		//Check URI
		boolean validURI = false;
		final List<RemoteConfig> remoteList = git.remoteList().call();
		for (final RemoteConfig remote : remoteList)
		{
			final List<URIish> URIs = remote.getURIs();
			for (final URIish URI : URIs)
			{
				if (URI.getRawPath().equals(repoURL))
				{
					validURI = true;
					return git;
				}
			}
		}

		return null;
	}

	public String getEasyExtensionsDir()
	{
		final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();

		final File tmpDir = new File(platformTempDir, EASY_EXTENSIONS_SUB_DIR);
		if (!tmpDir.isDirectory() && !tmpDir.mkdirs())
		{
			LOG.warn("Failed to create tmp directory '" + tmpDir.getAbsolutePath() + "'.");
		}

		return tmpDir.getAbsolutePath();
	}

	public ConfigurationService getConfigurationService()
	{
		return configurationService;
	}

	public void setConfigurationService(final ConfigurationService configurationService)
	{
		this.configurationService = configurationService;
	}

}
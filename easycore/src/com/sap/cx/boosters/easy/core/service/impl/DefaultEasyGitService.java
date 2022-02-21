/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
import org.eclipse.jgit.errors.RepositoryNotFoundException;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.URIish;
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
	public GIT_STATUS pullRepo(final String destFolder) throws Exception
	{
		final String repoURL = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String repoBranch = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH,
				"");

		if (repoURL == null)
		{
			return GIT_STATUS.INVALID_URL;
		}

		return pullRepo(repoURL, repoBranch, destFolder);
	}

	@Override
	public GIT_STATUS pullRepo(final String repoURL, final String repoBranch, final String destFolder) throws Exception
	{
		String myRepoBranch;

		if (repoBranch == null || repoBranch.equals(""))
		{
			myRepoBranch = null;
		}
		else
		{
			myRepoBranch = repoBranch;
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
				Git.cloneRepository().setURI(repoURL).setBranch(myRepoBranch).setDirectory(directory).call();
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
				if (te.getMessage().contains("Authentication is required but no CredentialsProvider has been registered"))
				{
					return GIT_STATUS.AUTHENTICATION_REQUIRED;
				}
				if (te.getMessage().contains("Remote branch '" + repoBranch + "' not found in upstream origin"))
				{
					return GIT_STATUS.BRANCH_NOT_FOUND;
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
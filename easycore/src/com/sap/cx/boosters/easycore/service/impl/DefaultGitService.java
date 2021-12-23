/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easycore.service.impl;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
import org.eclipse.jgit.errors.RepositoryNotFoundException;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.URIish;

import com.sap.cx.boosters.easycore.constants.EasyCoreConstants;
import com.sap.cx.boosters.easycore.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easycore.service.GitService;


public class DefaultGitService implements GitService
{
	private static final String JAVASCRIPT_MODULES_SUB_DIR = "javascript_modules";;
	private static final Logger LOG = Logger.getLogger(DefaultGitService.class);
	private ConfigurationService configurationService;

	@Override
	public GIT_STATUS pullRepo() throws Exception
	{
		return pullRepo(getJavaScriptModulesDir());
	}

	@Override
	public GIT_STATUS pullRepo(final String path) throws Exception
	{
		final String repoURI = configurationService.getConfiguration().getString("easycore.javascript_modules.uri");
		final String repoBranch = configurationService.getConfiguration().getString("easycore.javascript_modules.repoBranch", "");

		if (repoURI == null)
		{
			return GIT_STATUS.INVALID_URI;
		}

		return pullRepo(repoURI, repoBranch, path);
	}

	@Override
	public GIT_STATUS pullRepo(final String repoURI, final String repoBranch, final String path) throws Exception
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

		final Git git = getRepo(path, repoURI);
		if (git != null)
		{
			git.checkout().setName(myRepoBranch).call();
		}
		else
		{
			final File directory = new File(path);
			FileUtils.deleteDirectory(directory);

			try
			{
				Git.cloneRepository().setURI(repoURI).setBranch(myRepoBranch).setDirectory(directory).call();
			}
			catch (final InvalidRemoteException ire)
			{
				return EasyCoreConstants.GIT_STATUS.INVALID_URI;
			}
			catch (final TransportException te)
			{
				if (te.getMessage().contains("cannot open git-upload-pack"))
				{
					return EasyCoreConstants.GIT_STATUS.INVALID_URI;
				}
				if (te.getMessage().contains("Authentication is required but no CredentialsProvider has been registered"))
				{
					return EasyCoreConstants.GIT_STATUS.AUTHENTICATION_REQUIRED;
				}
				if (te.getMessage().contains("Remote branch '" + repoBranch + "' not found in upstream origin"))
				{
					return EasyCoreConstants.GIT_STATUS.BRANCH_NOT_FOUND;
				}
				else
				{
					throw te;
				}
			}
		}
		return EasyCoreConstants.GIT_STATUS.DONE;
	}

	public Git getRepo(final String path, final String repoURI) throws IOException, GitAPIException
	{
		Git git = null;
		try
		{
			final File directory = new File(path);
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
				if (URI.getRawPath().equals(repoURI))
				{
					validURI = true;
					return git;
				}
			}
		}

		return null;
	}

	public String getJavaScriptModulesDir()
	{
		final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();

		final File tmpDir = new File(platformTempDir, JAVASCRIPT_MODULES_SUB_DIR);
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
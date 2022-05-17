/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import static org.eclipse.jgit.api.Git.open;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.commons.configuration.Configuration;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
import org.eclipse.jgit.errors.RepositoryNotFoundException;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.URIish;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.FileSystemUtils;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.service.EasyGitService;


public class DefaultEasyGitService implements EasyGitService
{
	private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyGitService.class);


	private static final String EASY_EXTENSIONS_SUB_DIR = "easy_extensions";

	private ConfigurationService configurationService;

	@Override
	public GIT_STATUS pullRepo(final String destFolder, final String secret) throws IOException, GitAPIException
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

		return pullRepo(repoURL, repoBranch, destFolder, userId, currSecret);
	}

	@Override
	public GIT_STATUS pullRepo(final String repoURL, final String repoBranch, final String destFolder, final String userId,
			final String secret) throws IOException, GitAPIException
	{
		final String myRepoBranch = Optional.ofNullable(repoBranch).filter(StringUtils::isNotBlank).orElse(null);
		UsernamePasswordCredentialsProvider authentication = null;

		// create authentication for cloning
		if (StringUtils.isNoneBlank(userId, secret))
		{
			authentication = new UsernamePasswordCredentialsProvider(userId, secret);
		}
		else
		{
			// if secret is not filled, maybe user name is filled. used as fallback
			final String token = Optional.ofNullable(StringUtils.trimToNull(secret)).filter(StringUtils::isNotBlank)
					.orElse(StringUtils.trimToNull(userId));
			// case for GitHub just authentication token
			authentication = new UsernamePasswordCredentialsProvider(token, "");
		}

		final Git git = getRepo(repoURL, myRepoBranch, destFolder);
		if (git == null)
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
				if (LOG.isInfoEnabled()) {
					LOG.info(String.format("could not fetch git repository from URL %s, and branch %s", repoURL, repoBranch), te);
				}
				return printGitStatus(te);
			}
		}
		return GIT_STATUS.DONE;
	}

	/**
	 * @throws TransportException
	 *            passing original exception higher
	 *
	 */
	private GIT_STATUS printGitStatus(final TransportException te) throws TransportException
	{
		final String msg = te.getMessage();
		if (msg.contains("cannot open git-upload-pack"))
		{
			return GIT_STATUS.INVALID_URL;
		}
		if (msg.contains("Authentication is required"))
		{
			return GIT_STATUS.AUTHENTICATION_REQUIRED;
		}
		if (msg.contains("not found in upstream"))
		{
			return GIT_STATUS.BRANCH_NOT_FOUND;
		}
		if (msg.contains("not authorized"))
		{
			return GIT_STATUS.NOT_AUTHORIZED;
		}
		throw te;
	}

	/**
	 * Returns {@link Git} instance only when contains {@link repoURL} in remote list.
	 *
	 * @param repoURL
	 *           searched URL in remote urls
	 * @param destFolder
	 *           directory where Git repository is looked for
	 * @param destFolder2
	 * @return returns {@link Git} instance if exists and matches URL from {@link repoURL}.
	 */
	public Git getRepo(final String repoURL, final String branch, final String destFolder) throws IOException, GitAPIException
	{
		final File directory = Paths.get(destFolder).toFile();
		try (final Git git = open(directory);)
		{
			if (!branch.equals(git.getRepository().getBranch()))
			{
				git.checkout().setName(branch).call();
			}
			//Check URI
			final List<RemoteConfig> remoteList = git.remoteList().call();
			for (final RemoteConfig remote : remoteList)
			{
				final List<URIish> uris = remote.getURIs();
				for (final URIish URI : uris)
				{
					if (URI.getRawPath().equals(repoURL))
					{
						return git;
					}
				}
			}


			if (LOG.isInfoEnabled())
			{
				LOG.info(String.format("could not find in GIT repo in dir: %s, URL: %s, branch: %s. Found only (%s)", destFolder,
						repoURL, branch,
						remoteList.stream().map(ToStringBuilder::reflectionToString).collect(Collectors.joining(", "))));
			}

		}
		catch (final RepositoryNotFoundException e)
		{
			LOG.info(String.format("There is no GIT repository in folder %s", destFolder), e);
			return null;
		}
		return null;
	}

	/**
	 * Returns root easy-extensions absolute path.
	 *
	 * @return Returns root easy-extensions absolute path.
	 */
	public String getEasyExtensionsDir()
	{
		final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();
		final File tmpDir = new File(platformTempDir, EASY_EXTENSIONS_SUB_DIR);
		if (!tmpDir.isDirectory() && !tmpDir.mkdirs() && LOG.isWarnEnabled())
		{
			LOG.warn(String.format("Failed to create tmp directory '%s'.", tmpDir.getAbsolutePath()));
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

	@Override
	public GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret)
			throws IOException, GitAPIException
	{
		LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);
		final String tmpdir = Files.createTempDirectory("gitValidations").toFile().getAbsolutePath();

		final GIT_STATUS result = this.pullRepo(repoURL, repoBranch, tmpdir, userId, secret);
		FileSystemUtils.deleteRecursively(Paths.get(tmpdir));
		return result;
	}

}
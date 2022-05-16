/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;

import java.lang.invoke.MethodHandles;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import javax.annotation.Resource;

import org.apache.commons.configuration.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.domain.Repository;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;


@Controller
@RequestMapping(value = "/easyhac")
public class EasyExtensionController
{

	/**
	 * String Constants
	 */
	private static final String MAIN = "main";
	private static final String DEFAULT_CLUSTER_ID = "0";
	private static final String CLUSTER_ID = "cluster.id";

	private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

	@Resource
	private ConfigurationService configurationService;

	@Resource
	private EasyExtensionService extensionService;

	@Resource
	private EasyGitService easyGitService;

	@Resource
	private EventService eventService;

	@GetMapping(value = "repositories", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public List<Repository> getRepositories()
	{
		return extensionService.getRepositories();
	}


	@GetMapping(value = "extensions")
	public String listExtensions(final Model model)
	{
		final Configuration c = getConfigurationService().getConfiguration();
		final String repoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String repoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, MAIN);
		final String userId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID);
		final String secret = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET);
		// if repoURL is set, then it is validated. otherwise 'false'
		final Boolean validated = c.getBoolean(EasyCoreConstants.CONFIG_EASY_REPOSITORY_VALIDATED,
				Optional.ofNullable(repoURL).map(StringUtils::isNotBlank).orElse(Boolean.FALSE));

		model.addAttribute("repoURL", repoURL);
		model.addAttribute("repoBranch", repoBranch);
		model.addAttribute("userId", userId);
		model.addAttribute("secret", secret);
		model.addAttribute("validated", validated);

		final List<EasyExtension> extensions = new ArrayList<>();

		if (StringUtils.isNotEmpty(repoURL) && StringUtils.isNotEmpty(repoBranch))
		{
			extensions.addAll(getExtensionService().getEasyExtensions());
			model.addAttribute("easyExtensions", extensions);
		}
		return "easyextensions";
	}

	@PostMapping("redeployExtns")
	@ResponseBody
	public String redeployExtensions(@RequestParam(required = false)
	final String secret, final Model model)
	{
		try
		{
			getExtensionService().reloadEasyExtensions(secret);
			final String clusterId = getConfigurationService().getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
			eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.REDEPLOYEXTENSIONS));
		}
		catch (final Exception ex)
		{
			LOG.error("Redeploy Extensions Failed: ", ex);
			return "configparam.redeploy.ext.error";
		}

		return "configparam.redeploy.ext.event.success";
	}

	protected GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret)
			throws Exception
	{
		LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);
		final String tmpdir = Files.createTempDirectory("gitValidations").toFile().getAbsolutePath();

		final GIT_STATUS result = easyGitService.pullRepo(repoURL, repoBranch, tmpdir, userId, secret);
		FileSystemUtils.deleteRecursively(Paths.get(tmpdir));
		return result;
	}

	@PostMapping("configUpdate")
	@ResponseBody
	public String execute(@RequestParam
	final String repoURL, @RequestParam
	final String repoBranch, @RequestParam(required = false)
	final String userId, @RequestParam(required = false)
	final String secret) throws Exception
	{
		LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);
		final Configuration c = getConfigurationService().getConfiguration();
		final String currRepoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String currRepoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH);
		final String currUserId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID);
		final String currSecret = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET);

		final GIT_STATUS result = validate(repoURL, repoBranch, userId, secret);

		// wrong repo configuration
		if (!GIT_STATUS.DONE.equals(result))
		{
			c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_VALIDATED, Boolean.FALSE);
			LOG.warn("could not pull repository with given credentials. Error: {}, URL: {}, branch: {}, ", result, repoURL,
					repoBranch, userId);
			return result.name();
		}

		c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_VALIDATED, Boolean.TRUE);
		// send successful information when it is validated and data haven't been changed
		if (currRepoURL.equals(repoURL) && currRepoBranch.equals(repoBranch) && Objects.equals(currUserId, userId)
				&& Objects.equals(currSecret, secret))
		{
			return "configparam.gitrepo.nochange";
		}
		else
		{
			final GIT_STATUS pullRepoStatus = easyGitService.pullRepo(repoURL, repoBranch, easyGitService.getEasyExtensionsDir(),
					userId, secret);
			if (pullRepoStatus.equals(GIT_STATUS.DONE))
			{
				// storing in configuration in-memory
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL, repoURL);
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, repoBranch);
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, userId);
				LOG.info("GIT credentials have been stored in memory and broadcasted.");
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, secret);
				getExtensionService().reloadEasyExtensions(secret);

				final String clusterId = getConfigurationService().getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
				eventService.publishEvent(
						new EasyExtensionUpdateEvent(clusterId, UpdateEventType.CONFIG_UPDATE, repoURL, repoBranch, userId, secret));
				return "configparam.gitrepo.update.success";
			}
			return pullRepoStatus.name();
		}
	}

	@GetMapping("results")
	@ResponseBody
	public List<EasyExtension> getEasyExtensions()
	{
		return getExtensionService().getEasyExtensions();
	}


	/**
	 * @return the extensionService
	 */
	public EasyExtensionService getExtensionService()
	{
		return extensionService;
	}

	/**
	 * @param extensionService
	 *           the extensionService to set
	 */
	public void setExtensionService(final EasyExtensionService extensionService)
	{
		this.extensionService = extensionService;
	}

	/**
	 * @return the configurationService
	 */
	public ConfigurationService getConfigurationService()
	{
		return configurationService;
	}

	/**
	 * @param configurationService
	 *           the configurationService to set
	 */
	public void setConfigurationService(final ConfigurationService configurationService)
	{
		this.configurationService = configurationService;
	}

}

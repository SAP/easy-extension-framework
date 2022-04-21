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
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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


	@GetMapping(value = "extensions")
	public String listExtensions(final Model model)
	{
		final Configuration c = configurationService.getConfiguration();
		final String repoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String repoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, MAIN);
		final String userId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID);
		final String secret = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET);
		final boolean shouldStoreSecret = c.getBoolean(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET_STORE_FLAG, false);

		model.addAttribute("repoURL", repoURL);
		model.addAttribute("repoBranch", repoBranch);
		model.addAttribute("userId", userId);
		model.addAttribute("secret", "");
		model.addAttribute("shouldStoreSecret", shouldStoreSecret);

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
			final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
			eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.REDEPLOYEXTENSIONS));
		}
		catch (final Exception ex)
		{
			LOG.error("Redeploy Extensions Failed: ", ex);
			return "configparam.redeploy.ext.error";
		}

		return "configparam.redeploy.ext.event.success";
	}

	@PostMapping("redeployBeans")
	@ResponseBody
	public String redeployBeans(@RequestParam(required = false)
	final String secret, final Model model)
	{
		try
		{
			getExtensionService().reloadEasyBeans(secret);
			final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
			eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.REDEPLOYBEANS));
		}
		catch (final Exception ex)
		{
			LOG.error("Reload Extensions Failed: ", ex);
			return "configparam.redeploy.beans.error";
		}

		return "configparam.redeploy.beans.event.success";
	}

	@PostMapping("validate")
	@ResponseBody
	public String validate(@RequestParam
	final String repoURL, @RequestParam
	final String repoBranch, @RequestParam(required = false)
	final String userId, @RequestParam(required = false)
	final String secret, @RequestParam(name = "add-authentication", required = false)
	final String credentials) throws Exception
	{
		LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);
		final Configuration c = configurationService.getConfiguration();

		final Boolean creds = StringUtils.isNotEmpty(Optional.ofNullable(credentials).orElse(null));

		final String tmpdir = Files.createTempDirectory("gitValidations").toFile().getAbsolutePath();

		final GIT_STATUS result = easyGitService.pullRepo(repoURL, repoBranch, tmpdir, userId, secret, creds);
		FileSystemUtils.deleteRecursively(Paths.get(tmpdir));
		return result.name();
	}

	@PostMapping("configUpdate")
	@ResponseBody
	public String execute(@RequestParam
	final String repoURL, @RequestParam
	final String repoBranch, @RequestParam(required = false)
	final String userId, @RequestParam(required = false)
	final String secret, @RequestParam(name = "add-authentication", required = false)
	final String credentials) throws Exception
	{
		LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);
		final Configuration c = configurationService.getConfiguration();
		final String currRepoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String currRepoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH);
		final String currUserId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID);
		final String currSecret = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET);
		final boolean shouldStoreSecret = c.getBoolean(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET_STORE_FLAG, false);
		final Boolean creds = StringUtils.isNotEmpty(Optional.ofNullable(credentials).orElse(null));

		if (currRepoURL.equals(repoURL) && currRepoBranch.equals(repoBranch) && Objects.equals(currUserId, userId)
				&& Objects.equals(currSecret, secret))
		{
			return "configparam.gitrepo.nochange";
		}
		else
		{
			final GIT_STATUS pullRepoStatus = easyGitService.pullRepo(repoURL, repoBranch, easyGitService.getEasyExtensionsDir(),
					userId, secret, creds);
			if (pullRepoStatus.equals(GIT_STATUS.DONE))
			{
				// storing in configuration in-memory
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL, repoURL);
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, repoBranch);
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, userId);
				if (shouldStoreSecret)
				{
					LOG.info("GIT credentials have been stored in memory and broadcasted.");
					c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, secret);
				}
				getExtensionService().reloadEasyExtensions(secret);

				final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
				eventService.publishEvent(
						new EasyExtensionUpdateEvent(clusterId, UpdateEventType.CONFIG_UPDATE, repoURL, repoBranch, userId, secret));
			}
			else
			{
				LOG.warn("could not pull repository with given credentials. Error: {}, URL: {}, branch: {}, ", pullRepoStatus,
						repoURL, repoBranch, userId);
				return "configparam.gitrepo.error";
			}
		}

		return "configparam.gitrepo.update.success";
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

}

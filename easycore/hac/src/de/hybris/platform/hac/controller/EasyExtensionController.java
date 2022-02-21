/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;

import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Resource;

import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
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
@RequestMapping(value = "/easyhac/")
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

	@RequestMapping(value = "extensions", method = RequestMethod.GET)
	public String listExtensions(final Model model) throws Exception
	{

		final String repoURL = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String repoBranch = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH,
				MAIN);

		model.addAttribute("repoURL", repoURL);
		model.addAttribute("repoBranch", repoBranch);

		final List<EasyExtension> extensions = new ArrayList<EasyExtension>();

		if (StringUtils.isNotEmpty(repoURL) && StringUtils.isNotEmpty(repoBranch))
		{
			extensions.addAll(getExtensionService().getEasyExtensions());
			model.addAttribute("easyExtensions", extensions);
		}
		return "easyextensions";
	}

	@PostMapping("/redeployExtns")
	@ResponseBody
	public String redeployExtensions(final Model model) throws Exception
	{
		try
		{
			getExtensionService().reloadEasyExtensions();
		}
		catch (final Exception ex)
		{
			LOG.error("Redeploy Extensions Failed: ", ex);
		}
		final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
		eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.REDEPLOYEXTENSIONS));

		return "";
	}

	@PostMapping("/redeployBeans")
	@ResponseBody
	public String redeployBeans(final Model model) throws Exception
	{
		try
		{
			getExtensionService().reloadEasyBeans();
		}
		catch (final Exception ex)
		{
			LOG.error("Reload Extensions Failed: ", ex);
		}
		final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
		eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.REDEPLOYBEANS));

		return "";
	}

	@PostMapping("/configUpdate")
	@ResponseBody
	public String execute(@RequestParam
	final String repoURL, @RequestParam
	final String repoBranch, final Model model) throws Exception
	{
		LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);

		final String currRepoURL = configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
		final String currRepoBranch = configurationService.getConfiguration()
				.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH);
		if (currRepoURL.equals(repoURL) && currRepoBranch.equals(repoBranch))
		{
			return "configparam.gitrepo.nochange";
		}
		else if (easyGitService.pullRepo(repoURL, repoBranch, easyGitService.getEasyExtensionsDir()).equals(GIT_STATUS.DONE))
		{
			configurationService.getConfiguration().setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL, repoURL);
			configurationService.getConfiguration().setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, repoBranch);
			getExtensionService().reloadEasyExtensions();

			final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
			eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.CONFIG_UPDATE, repoURL, repoBranch));
		}
		else
		{
			return "configparam.gitrepo.error";
		}

		return "";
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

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;


@Controller
@RequestMapping(value = "/easyhac/")
public class EasyExtensionController
{

	/**
	 * String Constants
	 */
	private static final String MAIN = "main";
	private static final String EASY_EXTENSIONS_REPO_BRANCH = "easy.extensions_repo.branch";
	private static final String EASY_EXTENSIONS_REPO_URL = "easy.extensions_repo.url";
	private static final String DEFAULT_CLUSTER_ID = "0";
	private static final String CLUSTER_ID = "cluster.id";

	private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

	@Resource
	private ConfigurationService configurationService;

	@Resource
	private EasyExtensionService extensionService;

	@Resource
	private EventService eventService;

	@RequestMapping(value = "extensions", method = RequestMethod.GET)
	public String listExtensions(final Model model) throws Exception
	{

		final String repoURL = configurationService.getConfiguration().getString(EASY_EXTENSIONS_REPO_URL);
		final String repoBranch = configurationService.getConfiguration().getString(EASY_EXTENSIONS_REPO_BRANCH, MAIN);

		model.addAttribute("repoURL", repoURL);
		model.addAttribute("repoBranch", repoBranch);

		final List<EasyExtension> extensions = new ArrayList<EasyExtension>();

		if (StringUtils.isNotEmpty(repoURL) && StringUtils.isNotEmpty(repoBranch))
		{
			getExtensionService().getGroovyScriptEngine();
			extensions.addAll(getExtensionService().getEasyExtensions());
			model.addAttribute("easyExtensions", extensions);
		}
		return "easyextensions";
	}

	@RequestMapping(value = "/redeployExtns", method = RequestMethod.POST)
	public void redeployExtensions(final Model model) throws Exception
	{
		try
		{
			getExtensionService().reloadEasyExtensions();
		}
		catch (final Exception ex)
		{
			LOG.error("Reload Extensions Failed: ", ex);
		}
		final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
		eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.REDEPLOYEXTENSIONS));
	}

	@RequestMapping(value = "/redeployBeans", method = RequestMethod.POST)
	public void redeployBeans(final Model model) throws Exception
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
	}

	@PostMapping("/configUpdate")
	@ResponseBody
	public String execute(@RequestParam
	final String repoURL, @RequestParam
	final String repoBranch, final Model model) throws Exception
	{
		configurationService.getConfiguration().setProperty(EASY_EXTENSIONS_REPO_URL, repoURL);
		configurationService.getConfiguration().setProperty(EASY_EXTENSIONS_REPO_BRANCH, repoBranch);
		getExtensionService().reloadEasyExtensions();
		LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);
		final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
		eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.CONFIG_UPDATE, repoURL, repoBranch));
		return listExtensions(model);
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

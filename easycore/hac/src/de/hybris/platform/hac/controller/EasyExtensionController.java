/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.NoSuchElementException;

import javax.annotation.Resource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.domain.Repository;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;


@Controller
@RequestMapping(value = "/easyhac")
public class EasyExtensionController
{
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
		return "easyextensions";
	}

	@PostMapping(value = "repository/{code}/update", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<String> updateRepository(@PathVariable
	final String code)
	{
		try
		{
			extensionService.updateRepository(code);
			final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
			eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.CONFIG_UPDATE, code));
			return ResponseEntity.status(HttpStatus.OK).build();
		}
		catch (final NoSuchElementException e)
		{
			LOG.info(String.format("couldn't find repository with code: %s", code), e);
			return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
		}
		catch (final IOException e)
		{
			LOG.error(String.format("could not update git repository for Repository(code: %s)", code), e);
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("repository.update.error");
		}
	}

	@PostMapping("repository/{code}/redeploy")
	@ResponseBody
	public String redeployExtensions(@PathVariable
	final String code)
	{
		try
		{
			extensionService.reloadEasyExtensions(code);
			final String clusterId = configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
			eventService.publishEvent(new EasyExtensionUpdateEvent(clusterId, UpdateEventType.REDEPLOYEXTENSIONS, code));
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
}

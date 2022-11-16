/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.listener;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;

import org.apache.commons.configuration.Configuration;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.util.Optional;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;


/**
 * The type Easy ext redeploy listener.
 */
public class EasyExtRedeployListener extends AbstractEventListener<EasyExtensionUpdateEvent> {

	private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
	private static final String CLUSTER_ID = "cluster.id";

	private final ConfigurationService configurationService;
	private final EasyExtensionService easyExtensionService;
	private final GenericDao<RepositoryModel> repositoryDao;

	private final UserService userService;

	/**
	 * Instantiates a new Easy ext redeploy listener.
	 *
	 * @param configurationService the configuration service
	 * @param extensionService     the extension service
	 * @param repositoryDao        the repository dao
	 * @param userService          the user service
	 */
	public EasyExtRedeployListener(final ConfigurationService configurationService, final EasyExtensionService extensionService,
								   final GenericDao<RepositoryModel> repositoryDao, final UserService userService)
	{
		this.configurationService = configurationService;
		this.easyExtensionService = extensionService;
		this.repositoryDao = repositoryDao;
		this.userService = userService;
	}


	/**
	 * This method is called by and processes the given event.
	 *
	 * @param event
	 *           the event to be processed
	 */
	@Override
	protected void onEvent(final EasyExtensionUpdateEvent event)
	{
		final Configuration c = getConfigurationService().getConfiguration();
		if (event.getClusterId().equals(c.getProperty(CLUSTER_ID)))
		{
			//For the same node id, no action required.
			return;
		}

		final List<RepositoryModel> repoList = repositoryDao.find(Map.of(RepositoryModel.CODE, event.getRepoCode()));
		repoList.stream().findFirst().ifPresent(repo -> {
			try
			{
				if (event.getEventType().equals(UpdateEventType.CONFIG_UPDATE)){
					getEasyExtensionService().updateRepository(repo.getCode());
				}else if(event.getEventType().equals(UpdateEventType.REDEPLOYEXTENSIONS))
				{
					if(null!=event.getEventOwner()) {
						getUserService().setCurrentUser(userService.getUserForUID(event.getEventOwner()));
					}
					getEasyExtensionService().reloadEasyExtensions(repo.getCode(), event.getGlobalDeploymentId());
				}
			}
			catch (final Exception ex)
			{
				LOG.error("Error occurred while executing redeploy listener!", ex);
			}
		});
	}


	/**
	 * Gets configuration service.
	 *
	 * @return the configurationService
	 */
	public ConfigurationService getConfigurationService()
	{
		return configurationService;
	}


	/**
	 * Gets easy extension service.
	 *
	 * @return the easyExtensionService
	 */
	public EasyExtensionService getEasyExtensionService()
	{
		return easyExtensionService;
	}

	/**
	 * Gets repository dao.
	 *
	 * @return the repository dao
	 */
	public GenericDao<RepositoryModel> getRepositoryDao() {
		return repositoryDao;
	}

	/**
	 * Gets user service.
	 *
	 * @return the user service
	 */
	public UserService getUserService() {
		return userService;
	}

}

package com.sap.cx.boosters.easy.core.listener;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;

import org.apache.commons.configuration.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.model.RepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;


public class EasyExtRedeployListener extends AbstractEventListener<EasyExtensionUpdateEvent>
{

	private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
	private static final String CLUSTER_ID = "cluster.id";

	private final ConfigurationService configurationService;
	private final EasyExtensionService easyExtensionService;
	private final GenericDao<RepositoryModel> repositoryDao;


	public EasyExtRedeployListener(final ConfigurationService configurationService, final EasyExtensionService extensionService,
			final GenericDao<RepositoryModel> repositoryDao)
	{
		this.configurationService = configurationService;
		this.easyExtensionService = extensionService;
		this.repositoryDao = repositoryDao;
	}


	/**
	 * This method is called by and processes the given event.
	 *
	 * @param event
	 *           the event to be processed
	 * @see #onApplicationEvent(ClusterCacheEvent)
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
				if (event.getEventType().equals(UpdateEventType.CONFIG_UPDATE)
						|| event.getEventType().equals(UpdateEventType.REDEPLOYEXTENSIONS))
				{
					getEasyExtensionService().reloadEasyExtensions(true, true, true, true, true, repo.getCode());
				}
			}
			catch (final Exception ex)
			{
				LOG.error("Easy Extension Reload from Repo failed!", ex);
			}
		});
	}


	/**
	 * @return the configurationService
	 */
	public ConfigurationService getConfigurationService()
	{
		return configurationService;
	}


	/**
	 * @return the easyExtensionService
	 */
	public EasyExtensionService getEasyExtensionService()
	{
		return easyExtensionService;
	}

}

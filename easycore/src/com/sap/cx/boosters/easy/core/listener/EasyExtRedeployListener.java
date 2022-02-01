package com.sap.cx.boosters.easy.core.listener;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;

import java.lang.invoke.MethodHandles;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;


public class EasyExtRedeployListener extends AbstractEventListener<EasyExtensionUpdateEvent>
{

	private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
	private static final String EASY_EXTENSIONS_REPO_BRANCH = "easy.extensions_repo.branch";
	private static final String EASY_EXTENSIONS_REPO_URL = "easy.extensions_repo.url";
	private static final String CLUSTER_ID = "cluster.id";

	private final ConfigurationService configurationService;
	private final EasyExtensionService easyExtensionService;


	public EasyExtRedeployListener(final ConfigurationService configurationService, final EasyExtensionService extensionService)
	{
		this.configurationService = configurationService;
		this.easyExtensionService = extensionService;
	}


	/**
	 * This method is called by and processes the given event.
	 *
	 * @param clusterCacheEvent
	 *           the event to be processed
	 * @see #onApplicationEvent(ClusterCacheEvent)
	 */
	@Override
	protected void onEvent(final EasyExtensionUpdateEvent easyExtUpdateEvent)
	{

		if (easyExtUpdateEvent.getClusterId().equals(getConfigurationService().getConfiguration().getProperty(CLUSTER_ID)))
		{
			//For the same node id, no action required.
			return;
		}

		final String clusterCacheResultString = null;
		if (easyExtUpdateEvent.getEventType().equals(UpdateEventType.CONFIG_UPDATE) && easyExtUpdateEvent.getRepoURL() != null
				&& easyExtUpdateEvent.getRepoBranch() != null)
		{
			// Update the configuration.
			LOG.debug("Executing redeploy for updated Config params Repo :{} Branch : {} ", easyExtUpdateEvent.getRepoURL(),
					easyExtUpdateEvent.getRepoBranch());
			getConfigurationService().getConfiguration().setProperty(EASY_EXTENSIONS_REPO_BRANCH,
					easyExtUpdateEvent.getRepoBranch());
			getConfigurationService().getConfiguration().setProperty(EASY_EXTENSIONS_REPO_URL, easyExtUpdateEvent.getRepoURL());
		}

		try
		{
			if (easyExtUpdateEvent.getEventType().equals(UpdateEventType.CONFIG_UPDATE)
					|| easyExtUpdateEvent.getEventType().equals(UpdateEventType.REDEPLOYEXTENSIONS))
			{
				getEasyExtensionService().reloadEasyExtensions();
			}
			else if (easyExtUpdateEvent.getEventType().equals(UpdateEventType.REDEPLOYBEANS))
			{
				getEasyExtensionService().reloadEasyBeans();
			}
		}
		catch (final Exception ex)
		{
			LOG.error(" Esay Extension Reload from Repo failed!", ex);
		}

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

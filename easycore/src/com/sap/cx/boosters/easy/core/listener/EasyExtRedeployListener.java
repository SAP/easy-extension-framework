package com.sap.cx.boosters.easy.core.listener;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;

import java.lang.invoke.MethodHandles;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;


public class EasyExtRedeployListener extends AbstractEventListener<EasyExtensionUpdateEvent>
{

	private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
	private static final String EASY_EXTENSIONS_REPO_BRANCH = "easy.extensions_repo.branch";
	private static final String EASY_EXTENSIONS_REPO_URL = "easy.extensions_repo.url";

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

		final String clusterCacheResultString = null;
		if (easyExtUpdateEvent.getRepoURL() != null && easyExtUpdateEvent.getRepoBranch() != null)
		{
			// Check the event
			LOG.debug("Executing redeploy for updated Config params Repo :{} Branch : {} ", easyExtUpdateEvent.getRepoURL(),
					easyExtUpdateEvent.getRepoBranch());
			configurationService.getConfiguration().setProperty(EASY_EXTENSIONS_REPO_BRANCH, easyExtUpdateEvent.getRepoBranch());
			configurationService.getConfiguration().setProperty(EASY_EXTENSIONS_REPO_URL, easyExtUpdateEvent.getRepoURL());
		}

		try
		{
			easyExtensionService.reloadEasyExtensions();
		}
		catch (final Exception ex)
		{
			LOG.error(" Esay Extension Reload from Repo failed!", ex);
		}

	}

}

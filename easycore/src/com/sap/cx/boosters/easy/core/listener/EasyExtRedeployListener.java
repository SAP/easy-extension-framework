package com.sap.cx.boosters.easy.core.listener;

import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.impl.AbstractEventListener;

import java.lang.invoke.MethodHandles;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.configuration.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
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

		if (Objects.equals(UpdateEventType.CONFIG_UPDATE, event.getEventType()) && StringUtils.isNotBlank(event.getRepoURL())
				&& StringUtils.isNotBlank(event.getRepoBranch()))
		{
			// Update the configuration.
			LOG.debug("Executing redeploy for updated Config params Repo :{} Branch : {} ", event.getRepoURL(),
					event.getRepoBranch());
			c.setProperty(EASY_EXTENSIONS_REPO_BRANCH, event.getRepoBranch());
			c.setProperty(EASY_EXTENSIONS_REPO_URL, event.getRepoURL());
			c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID,
					Optional.ofNullable(event.getUserId()).orElse(StringUtils.EMPTY));
			final boolean shouldStoreSecret = c.getBoolean(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET_STORE_FLAG, false);
			if (shouldStoreSecret)
			{
				LOG.info("GIT credentials have been stored in memory and broadcasted.");
				c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET,
						Optional.ofNullable(event.getPassword()).orElse(StringUtils.EMPTY));
			}
		}

		try
		{
			final String secret = event.getPassword();
			if (event.getEventType().equals(UpdateEventType.CONFIG_UPDATE)
					|| event.getEventType().equals(UpdateEventType.REDEPLOYEXTENSIONS))
			{

				getEasyExtensionService().reloadEasyExtensions(secret);
			}
			else if (event.getEventType().equals(UpdateEventType.REDEPLOYBEANS))
			{
				getEasyExtensionService().reloadEasyBeans(secret);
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

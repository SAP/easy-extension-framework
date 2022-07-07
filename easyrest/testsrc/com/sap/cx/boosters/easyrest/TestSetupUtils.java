/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest;

import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.internal.service.ServicelayerUtils;
import de.hybris.platform.testframework.ItemCreationLifecycleListener;
import de.hybris.platform.util.Config;
import de.hybris.platform.webservicescommons.testsupport.server.EmbeddedServerController;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;

import com.sap.cx.boosters.easyrest.ant.taskdefs.ExtendedInitPlatformAntPerformableImpl;
import com.sap.cx.boosters.easyrest.constants.EasyRestConstants;

import static de.hybris.platform.testframework.runlistener.ItemCreationListener.ITEM_CREATION_LIFECYCLE_LISTENER;


public class TestSetupUtils
{
	private static final String[] EXTENSIONS_TO_START = new String[] { EasyRestConstants.EXTENSIONNAME };
	private static final Logger LOG = LoggerFactory.getLogger(TestSetupUtils.class);

	private static boolean shouldLoadData()
	{
		if (ServicelayerUtils.isSystemInitialized())
		{
			// Check required data is there
			return false;
		}
		else
		{
			return true;
		}
	}

	private static boolean isEmbeddedServerDisabled()
	{
		if (!Config.getBoolean("easyrest.tests.embedded.server.enabled", false))
		{
			LOG.info("Ignoring embedded server");
			return true;
		}
		return false;
	}

	/**
	 * Re-register the ItemCreationLifecycleListener in the persistence pool after test system initialization
	 */
	private static void afterInitializeTestSystem()
	{
		final ApplicationContext ctx = Registry.getCoreApplicationContext();
		if (ctx.containsBean(ITEM_CREATION_LIFECYCLE_LISTENER))
		{
			final ItemCreationLifecycleListener itemCreationLifecycleListener = (ItemCreationLifecycleListener) ctx.getBean(
					ITEM_CREATION_LIFECYCLE_LISTENER);
			// re-register listener, unregister first to prevent duplication
			Registry.getCurrentTenant().getPersistencePool().unregisterPersistenceListener(itemCreationLifecycleListener);
			Registry.getCurrentTenant().getPersistencePool().registerPersistenceListener(itemCreationLifecycleListener);
		}
	}

	public static void loadData() throws Exception
	{
		if (shouldLoadData())
		{
			final String configFile = Config.getString("easyrest.tests.configFile", null);
			LOG.info("Initializing with configuration file '{}'...", configFile);
			ExtendedInitPlatformAntPerformableImpl initPlatformAntPerformable = new ExtendedInitPlatformAntPerformableImpl("junit",
					configFile);
			initPlatformAntPerformable.doPerform();
			LOG.info("Initialized");
		}
		else
		{
			LOG.info("Data are already loaded");
		}
	}

	public static void cleanData()
	{
		LOG.info("Clean data created for test");
		//restore original values

		afterInitializeTestSystem();
	}

	public static void startServer()
	{
		startServer(EXTENSIONS_TO_START);
	}

	public static void startServer(final String[] ext)
	{
		try
		{
			if (isEmbeddedServerDisabled())
				return;

			LOG.info("Starting embedded server");
			final EmbeddedServerController controller = Registry.getApplicationContext()
					.getBean("embeddedServerController", EmbeddedServerController.class);
			controller.start(ext);
			LOG.info("embedded server is running");
		}
		catch (Throwable t)
		{
			LOG.error("Unexpected error when starting server", t);
			throw t;
		}
	}

	public static void stopServer()
	{
		try
		{
			if (isEmbeddedServerDisabled())
				return;

			LOG.info("Stopping embedded server");
			final EmbeddedServerController controller = Registry.getApplicationContext().getBean(EmbeddedServerController.class);
			controller.stop();
			LOG.info("Stopped embedded server");
		}
		catch (Throwable t)
		{
			LOG.error("Unexpected error when stopping server", t);
			throw t;
		}
	}
}

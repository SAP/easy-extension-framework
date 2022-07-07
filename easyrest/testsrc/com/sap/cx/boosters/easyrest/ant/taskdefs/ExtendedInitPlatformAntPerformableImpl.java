package com.sap.cx.boosters.easyrest.ant.taskdefs;

import de.hybris.ant.taskdefs.InitPlatformAntPerformableImpl;
import de.hybris.platform.core.Initialization;

import org.apache.log4j.Logger;


/**
 * Extends {@link InitPlatformAntPerformableImpl} to be able to initialize the junit with project and core data for all extensions.
 */
public class ExtendedInitPlatformAntPerformableImpl extends InitPlatformAntPerformableImpl
{
	private static final Logger LOG = Logger.getLogger(ExtendedInitPlatformAntPerformableImpl.class);

	public ExtendedInitPlatformAntPerformableImpl()
	{
		super();
	}

	public ExtendedInitPlatformAntPerformableImpl(final String tenantID)
	{
		this(tenantID, null, "false");
	}

	public ExtendedInitPlatformAntPerformableImpl(final String tenantID, final String configurationFileName)
	{
		super(tenantID, configurationFileName);
	}

	public ExtendedInitPlatformAntPerformableImpl(final String tenantID, final String configurationFileName, final String dryRun)
	{
		super(tenantID, configurationFileName, dryRun);
	}

	@Override
	protected void performImpl() throws Exception
	{
		LOG.info("Performing " + getProcessName() + " for tenant <<" + tenantId + ">>");

		Initialization.doInitialize(createJspContext());
	}
}

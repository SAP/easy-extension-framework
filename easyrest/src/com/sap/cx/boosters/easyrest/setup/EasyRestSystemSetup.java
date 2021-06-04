/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.setup;

import de.hybris.platform.core.initialization.SystemSetup;

import com.sap.cx.boosters.easyrest.constants.EasyRestConstants;
import com.sap.cx.boosters.easyrest.service.EasyRestService;


@SystemSetup(extension = EasyRestConstants.EXTENSIONNAME)
public class EasyRestSystemSetup
{
	private final EasyRestService easyrestService;

	public EasyRestSystemSetup(final EasyRestService easyrestService)
	{
		this.easyrestService = easyrestService;
	}

	@SystemSetup(process = SystemSetup.Process.INIT, type = SystemSetup.Type.ESSENTIAL)
	public void createEssentialData()
	{

	}

}

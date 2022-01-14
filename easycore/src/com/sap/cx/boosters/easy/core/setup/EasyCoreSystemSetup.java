/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.setup;

import de.hybris.platform.core.initialization.SystemSetup;

import java.io.InputStream;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.service.EasyCoreService;


@SystemSetup(extension = EasyCoreConstants.EXTENSIONNAME)
public class EasyCoreSystemSetup
{
	private final EasyCoreService easyCoreService;

	public EasyCoreSystemSetup(final EasyCoreService easyCoreService)
	{
		this.easyCoreService = easyCoreService;
	}

	@SystemSetup(process = SystemSetup.Process.INIT, type = SystemSetup.Type.ESSENTIAL)
	public void createEssentialData()
	{
	}

	private InputStream getImageStream()
	{
		return EasyCoreSystemSetup.class.getResourceAsStream("/easycore/sap-hybris-platform.png");
	}
}

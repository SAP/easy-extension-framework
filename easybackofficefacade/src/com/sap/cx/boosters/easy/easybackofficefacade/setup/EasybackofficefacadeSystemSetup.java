/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackofficefacade.setup;

import static com.sap.cx.boosters.easy.easybackofficefacade.constants.EasybackofficefacadeConstants.PLATFORM_LOGO_CODE;

import de.hybris.platform.core.initialization.SystemSetup;

import java.io.InputStream;

import com.sap.cx.boosters.easy.easybackofficefacade.constants.EasybackofficefacadeConstants;
import com.sap.cx.boosters.easy.easybackofficefacade.service.EasybackofficefacadeService;


@SystemSetup(extension = EasybackofficefacadeConstants.EXTENSIONNAME)
public class EasybackofficefacadeSystemSetup
{
	private final EasybackofficefacadeService easybackofficefacadeService;

	public EasybackofficefacadeSystemSetup(final EasybackofficefacadeService easybackofficefacadeService)
	{
		this.easybackofficefacadeService = easybackofficefacadeService;
	}

	@SystemSetup(process = SystemSetup.Process.INIT, type = SystemSetup.Type.ESSENTIAL)
	public void createEssentialData()
	{
		easybackofficefacadeService.createLogo(PLATFORM_LOGO_CODE);
	}

	private InputStream getImageStream()
	{
		return EasybackofficefacadeSystemSetup.class.getResourceAsStream("/easybackofficefacade/sap-hybris-platform.png");
	}
}

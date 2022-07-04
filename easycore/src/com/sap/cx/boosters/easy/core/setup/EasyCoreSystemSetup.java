/*
 * Copyright (c) 2019 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.setup;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import de.hybris.platform.core.initialization.SystemSetup;


@SystemSetup(extension = EasyCoreConstants.EXTENSIONNAME)
public class EasyCoreSystemSetup
{
	@SystemSetup(process = SystemSetup.Process.INIT, type = SystemSetup.Type.ESSENTIAL)
	public void createEssentialData()
	{
		// Add any initial data to import
	}

}

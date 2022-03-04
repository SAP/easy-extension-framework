/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackofficefacade.service;

public interface EasybackofficefacadeService
{
	String getHybrisLogoUrl(String logoCode);

	void createLogo(String logoCode);
}

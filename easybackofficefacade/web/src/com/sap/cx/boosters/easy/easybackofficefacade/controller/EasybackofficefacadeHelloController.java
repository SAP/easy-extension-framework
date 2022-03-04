/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.easybackofficefacade.controller;

import static com.sap.cx.boosters.easy.easybackofficefacade.constants.EasybackofficefacadeConstants.PLATFORM_LOGO_CODE;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.sap.cx.boosters.easy.easybackofficefacade.service.EasybackofficefacadeService;


@Controller
public class EasybackofficefacadeHelloController
{
	@Autowired
	private EasybackofficefacadeService easybackofficefacadeService;

	@RequestMapping(value = "/", method = RequestMethod.GET)
	public String printWelcome(final ModelMap model)
	{
		model.addAttribute("logoUrl", easybackofficefacadeService.getHybrisLogoUrl(PLATFORM_LOGO_CODE));
		return "welcome";
	}
}

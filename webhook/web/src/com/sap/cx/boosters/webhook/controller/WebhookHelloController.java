/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.sap.cx.boosters.webhook.constants.WebhookConstants;
import com.sap.cx.boosters.webhook.service.WebhookService;



@Controller
public class WebhookHelloController {


	@Autowired
	private WebhookService webhookService;

	private static final Logger LOG = LoggerFactory.getLogger(WebhookController.class);


	//@RequestMapping(value = "/", method = RequestMethod.GET)
	@RequestMapping(value = "/printWelcome", method = RequestMethod.GET)
	public String printWelcome(final ModelMap model) {

		model.addAttribute("logoUrl", webhookService.getHybrisLogoUrl(WebhookConstants.PLATFORM_LOGO_CODE));
		System.out.println("WebhookHelloController Received:" + model);
		return "welcome from WebhookHelloController!";
	}







}

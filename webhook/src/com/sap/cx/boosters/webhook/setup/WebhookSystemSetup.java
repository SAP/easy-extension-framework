/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.webhook.setup;

import static com.sap.cx.boosters.webhook.constants.WebhookConstants.PLATFORM_LOGO_CODE;

import de.hybris.platform.core.initialization.SystemSetup;

import java.io.InputStream;

import com.sap.cx.boosters.webhook.constants.WebhookConstants;
import com.sap.cx.boosters.webhook.service.WebhookService;


@SystemSetup(extension = WebhookConstants.EXTENSIONNAME)
public class WebhookSystemSetup
{
	private final WebhookService webhookService;

	public WebhookSystemSetup(final WebhookService webhookService)
	{
		this.webhookService = webhookService;
	}

	@SystemSetup(process = SystemSetup.Process.INIT, type = SystemSetup.Type.ESSENTIAL)
	public void createEssentialData()
	{
		webhookService.createLogo(PLATFORM_LOGO_CODE);
	}

	private InputStream getImageStream()
	{
		return WebhookSystemSetup.class.getResourceAsStream("/webhook/sap-hybris-platform.png");
	}
}

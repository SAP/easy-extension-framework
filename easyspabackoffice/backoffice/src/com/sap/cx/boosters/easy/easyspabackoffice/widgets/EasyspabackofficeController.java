/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved
 */
package com.sap.cx.boosters.easy.easyspabackoffice.widgets;

import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.log4j.Logger;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.select.annotation.WireVariable;
import org.zkoss.zul.Label;

import com.hybris.cockpitng.util.DefaultWidgetController;

import com.sap.cx.boosters.easy.easyspabackoffice.services.EasyspabackofficeService;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;


public class EasyspabackofficeController extends DefaultWidgetController
{
	private static final Logger LOG = Logger.getLogger(EasyspabackofficeController.class);
	private static final long serialVersionUID = 1L;
	private static final String URL = "easyspabackoffice.url";

	@WireVariable
	private transient EasyspabackofficeService easyspabackofficeService;

	@WireVariable
	private transient ConfigurationService configurationService;

	@Override
	public void initialize(final Component comp)
	{
		super.initialize(comp);
		LOG.info("Current Jalo Session is " + JaloSession.getCurrentSession().toString());
		LOG.info("Attribute Map Contains " + JaloSession.getCurrentSession().getAttributes());
	}


	public String getJwtToken()
	{
		// storing the jwt token in the session context
		return (String)(JaloSession.getCurrentSession().getAttribute("jwtToken-backoffice"));
	}

	public String getSpaBackofficeLink()
	{
		String encodedJwtToken = URLEncoder.encode(getJwtToken(), StandardCharsets.UTF_8);
		return configurationService.getConfiguration().getString(URL) + "/login?jwtToken=" + encodedJwtToken;
	}
}

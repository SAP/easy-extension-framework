/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.configuration.Configuration;
import org.zkoss.zk.ui.Executions;

import javax.annotation.Resource;


public class EasyRestSwaggerAction implements CockpitAction<EasyRestModel, Object>
{
	private static final String PROPERTY_SWAGGER_BASE_URL = "easyrest.swagger.url";

	@Resource
	private ConfigurationService configurationService;

	@Override
	public ActionResult<Object> perform(ActionContext<EasyRestModel> actionContext)
	{
		final Configuration configuration = configurationService.getConfiguration();
		final String baseUrl = configuration.getString(PROPERTY_SWAGGER_BASE_URL);

		Executions.getCurrent().sendRedirect(baseUrl + "/#/default/" + actionContext.getData().getPath(),"_blank");
		return new ActionResult<>(ActionResult.SUCCESS);
	}

}

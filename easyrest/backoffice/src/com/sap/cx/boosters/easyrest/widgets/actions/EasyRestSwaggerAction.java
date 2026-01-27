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
import org.apache.commons.configuration2.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.zkoss.zk.ui.Execution;
import org.zkoss.zk.ui.Executions;

import jakarta.annotation.Resource;


public class EasyRestSwaggerAction implements CockpitAction<EasyRestModel, Object> {
    private static final String PROPERTY_SWAGGER_BASE_URL = "easyrest.swagger.baseUrl";

    private static final String PROPERTY_CCV2_BASE_URL = "ccv2.services.api.url.0";

    private static final String DEFAULT_GROUP = "Default";

    @Resource
    private ConfigurationService configurationService;

    @Override
    public ActionResult<Object> perform(ActionContext<EasyRestModel> actionContext) {
        final Configuration configuration = configurationService.getConfiguration();
        String baseUrl = configuration.getString(PROPERTY_SWAGGER_BASE_URL);

        final Execution currentExecution = Executions.getCurrent();
        if (StringUtils.isBlank(baseUrl)) {
            baseUrl = configuration.getString(PROPERTY_CCV2_BASE_URL);
            if (StringUtils.isBlank(baseUrl)) {
                baseUrl = "https://" + currentExecution.getLocalName() + ":" + currentExecution.getLocalPort();
            }
            baseUrl = baseUrl + "/easyrest/swagger-ui";
        }
        String groupName;
        if (null != actionContext.getData().getEasyRestGroup()) {
            groupName = actionContext.getData().getEasyRestGroup().getName();
        }else{
            groupName = DEFAULT_GROUP;
        }
        currentExecution.sendRedirect(baseUrl + "/#/" + groupName + "/" + actionContext.getData().getPath(), "_blank");
        return new ActionResult<>(ActionResult.SUCCESS);
    }

}

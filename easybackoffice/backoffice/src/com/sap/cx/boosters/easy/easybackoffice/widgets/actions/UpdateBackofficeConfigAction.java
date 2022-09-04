/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;

public class UpdateBackofficeConfigAction implements CockpitAction<Object, Object> {

    private static final Logger LOG = LoggerFactory.getLogger(UpdateBackofficeConfigAction.class);

    @Resource
    private EventService eventService;

    @Resource
    private ConfigurationService configurationService;

    @Override
    public ActionResult<Object> perform(ActionContext<Object> ctx) {
        String path = configurationService.getConfiguration().getString("backoffice.configuration.to.update.path");
        if (null == path) {
            return new ActionResult<>(ActionResult.ERROR, ctx.getLabel("updatebackofficeconfigaction.error.nullpath.message"));
        } else {
            BackofficeConfigurationUpdateEvent event = new BackofficeConfigurationUpdateEvent();
            event.setConfigurationPath(path);
            eventService.publishEvent(event);
        }
        return new ActionResult<>(ActionResult.SUCCESS, getConfirmationMessage(ctx));
    }

    @Override
    public boolean canPerform(ActionContext<Object> ctx) {
        return true;
    }

    @Override
    public boolean needsConfirmation(ActionContext<Object> ctx) {
        return false;
    }

    @Override
    public String getConfirmationMessage(ActionContext<Object> ctx) {
        return ctx.getLabel("updatebackofficeconfigaction.confirmation.message");
    }
}

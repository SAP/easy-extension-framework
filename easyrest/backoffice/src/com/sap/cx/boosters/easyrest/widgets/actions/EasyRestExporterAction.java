/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.hybris.cockpitng.engine.impl.AbstractComponentWidgetAdapterAware;

import java.util.Collection;

public class EasyRestExporterAction extends AbstractComponentWidgetAdapterAware implements CockpitAction<Collection, String> {

    @Override
    public ActionResult<String> perform(ActionContext<Collection> actionContext) {
        if(actionContext.getData() != null) {
            this.sendOutput("data", actionContext.getData());
        }
        return new ActionResult(ActionResult.SUCCESS);
    }

    @Override
    public boolean canPerform(ActionContext<Collection> actionContext) {
        return actionContext.getData() != null && !actionContext.getData().isEmpty();
    }
}

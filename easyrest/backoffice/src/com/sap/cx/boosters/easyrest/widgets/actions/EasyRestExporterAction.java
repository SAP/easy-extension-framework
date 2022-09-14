/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.hybris.cockpitng.engine.impl.AbstractComponentWidgetAdapterAware;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;


public class EasyRestExporterAction extends AbstractComponentWidgetAdapterAware implements CockpitAction<Object, Object> {

    private Collection<Object> extractData(final ActionContext<Object> actionContext) {
        Collection<Object> extractedData;
        final Object data = actionContext.getData();

        if(data == null) {
            extractedData = Collections.emptyList();
        } else if(data instanceof Collection) {
            extractedData = (Collection) data;
        } else {
            extractedData = new ArrayList<>();
            extractedData.add(data);
        }

        return extractedData;
    }

    @Override
    public ActionResult<Object> perform(ActionContext<Object> actionContext) {
        this.sendOutput("data", extractData(actionContext));

        return new ActionResult<>(ActionResult.SUCCESS);
    }

    @Override
    public boolean canPerform(ActionContext<Object> actionContext) {
        return !extractData(actionContext).isEmpty();
    }
}


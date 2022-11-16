/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.hybris.cockpitng.engine.impl.AbstractComponentWidgetAdapterAware;

import java.util.HashMap;
import java.util.Map;

/**
 * The type Easy backoffice action.
 */
public class EasyBackofficeAction extends AbstractComponentWidgetAdapterAware implements CockpitAction<Object, Object> {
    private static final String CURRENT_ITEM = "currentItem";
    private static final String SOCKET_OUT_ACTION_DATA = "actionData";

    @Override
    public ActionResult<Object> perform(ActionContext<Object> ctx) {
        Object contextData = ctx.getData();
        if (contextData == null) {
            return new ActionResult<>(ActionResult.ERROR);
        }

        Map<String, Object> actionData = new HashMap<>(ctx.getParameters());

        actionData.putIfAbsent(CURRENT_ITEM, contextData);

        this.sendOutput(SOCKET_OUT_ACTION_DATA, actionData);
        return new ActionResult<>("success");
    }


}

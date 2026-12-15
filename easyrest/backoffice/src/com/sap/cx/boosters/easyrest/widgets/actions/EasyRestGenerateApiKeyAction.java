/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.hybris.cockpitng.engine.impl.AbstractComponentWidgetAdapterAware;
import com.sap.cx.boosters.easyrest.model.EasyRestApiClientModel;

public class EasyRestGenerateApiKeyAction extends AbstractComponentWidgetAdapterAware implements CockpitAction<EasyRestApiClientModel, EasyRestApiClientModel> {

    @Override
    public ActionResult<EasyRestApiClientModel> perform(final ActionContext<EasyRestApiClientModel> actionContext) {

        this.sendOutput("clientDetails", actionContext.getData());
        ActionResult<EasyRestApiClientModel> actionResult = new ActionResult<>(ActionResult.SUCCESS);
        actionResult.getStatusFlags().add(ActionResult.StatusFlag.OBJECT_PERSISTED);
        return actionResult;
    }
}

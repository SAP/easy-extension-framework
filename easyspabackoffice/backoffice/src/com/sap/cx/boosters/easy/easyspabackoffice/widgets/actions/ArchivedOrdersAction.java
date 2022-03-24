package com.sap.cx.boosters.easy.easyspabackoffice.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.hybris.cockpitng.engine.impl.AbstractComponentWidgetAdapterAware;

public class ArchivedOrdersAction extends AbstractComponentWidgetAdapterAware implements CockpitAction<Object, Object> {
    private static final String SOCKET_OUT_CURRENT_CUSTOMER = "currentCustomer";

    @Override
    public ActionResult<Object> perform(ActionContext<Object> ctx) {
        Object contextData = ctx.getData();
        if (contextData == null) {
            return new ActionResult<>(ActionResult.ERROR);
        }

        this.sendOutput(SOCKET_OUT_CURRENT_CUSTOMER, contextData);
        return new ActionResult<>("success");
    }
}

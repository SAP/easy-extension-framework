package com.sap.cx.boosters.easy.easyspabackoffice.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import de.hybris.platform.core.model.user.CustomerModel;
import de.hybris.platform.util.Config;
import org.zkoss.bind.BindUtils;

public class ArchivedOrdersController extends AbstractWidgetViewModel {
    private String iframeSrc;

    public String getIframeSrc() {
        return iframeSrc;
    }

    @SocketEvent(socketId = "currentCustomer")
    public void setIframeSrc(final Object customerObject) {
        this.iframeSrc = String.format(
                "%s/minified/orders/%s",
                Config.getParameter("easyspabackoffice.url"),
                (((CustomerModel) customerObject)).getUid());
        BindUtils.postNotifyChange(null, null, this, "iframeSrc");
    }
}

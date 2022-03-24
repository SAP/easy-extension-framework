package com.sap.cx.boosters.easy.easyspabackoffice.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import com.hybris.cockpitng.util.DefaultWidgetController;
import de.hybris.platform.core.model.user.CustomerModel;
import org.zkoss.bind.BindUtils;

public class ArchivedOrdersController extends DefaultWidgetController {
    private String iFrameSrc;

    public String getIFrameSrc() {
        return iFrameSrc;
    }

    @SocketEvent(socketId = "currentCustomer")
    public void setIFrameSrc(final Object customerObject) {
        this.iFrameSrc = String.format("http://localhost:4200/%s", (((CustomerModel) customerObject)).getUid());
        BindUtils.postNotifyChange(null, null, this, "iFrameSrc");
    }
}
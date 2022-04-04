package com.sap.cx.boosters.easy.easyspabackoffice.widgets;

import com.hybris.cockpitng.annotations.SocketEvent;
import de.hybris.platform.core.model.user.CustomerModel;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.util.Config;
import org.zkoss.bind.BindUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class OrdersController extends AbstractWidgetViewModel {
    private String iframeSrc;

    public String getIframeSrc() {
        return iframeSrc;
    }

    @SocketEvent(socketId = "currentCustomer")
    public void setIframeSrc(final Object customerObject) {
        this.iframeSrc = String.format(
                "%s/login?jwtToken=%s&redirect=simple/orders/%s",
                Config.getParameter("easyspabackoffice.url"),
                URLEncoder.encode(
                        (String) (JaloSession.getCurrentSession().getAttribute("jwtToken-backoffice")),
                        StandardCharsets.UTF_8),
                (((CustomerModel) customerObject)).getUid());
        BindUtils.postNotifyChange(null, null, this, "iframeSrc");
    }
}

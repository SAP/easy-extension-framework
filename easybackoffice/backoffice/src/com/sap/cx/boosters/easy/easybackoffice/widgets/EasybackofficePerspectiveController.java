/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved
 */
package com.sap.cx.boosters.easy.easybackoffice.widgets;

import com.hybris.cockpitng.util.DefaultWidgetController;
import com.sap.cx.boosters.easy.easybackoffice.services.EasybackofficeService;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.select.annotation.WireVariable;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;


public class EasybackofficePerspectiveController extends DefaultWidgetController {
    private static final Logger LOG = LoggerFactory.getLogger(EasybackofficePerspectiveController.class);

    private static final String URL = "easy.spabackoffice.url";

    @WireVariable
    private transient EasybackofficeService easybackofficeService;

    @WireVariable
    private transient ConfigurationService configurationService;

    @Override
    public void initialize(final Component comp) {
        super.initialize(comp);
        LOG.debug("Current Jalo Session is {}", JaloSession.getCurrentSession());
        LOG.debug("Attribute Map Contains {}", JaloSession.getCurrentSession().getAttributes());
    }

    public String getJwtToken() {
        // storing the jwt token in the session context
        return (String) (JaloSession.getCurrentSession().getAttribute("jwtToken-backoffice"));
    }

    public String getSpaBackofficeLink() {
        String encodedJwtToken = URLEncoder.encode(getJwtToken(), StandardCharsets.UTF_8);
        return configurationService.getConfiguration().getString(URL) + "/login?jwtToken=" + encodedJwtToken;
    }
}

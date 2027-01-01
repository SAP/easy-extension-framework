/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved
 */
package com.sap.cx.boosters.easy.easybackoffice.widgets;

import com.hybris.cockpitng.util.DefaultWidgetController;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.select.annotation.WireVariable;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;


public class EasybackofficePerspectiveController extends DefaultWidgetController {
    private static final Logger LOG = LoggerFactory.getLogger(EasybackofficePerspectiveController.class);

    private static final String URL = "easy.spabackoffice.url";
    private static final String JWT_TOKEN_ATTRIBUTE = "jwtToken-backoffice";

    @WireVariable
    private transient ConfigurationService configurationService;

    @Override
    public void initialize(final Component comp) {
        super.initialize(comp);
        LOG.debug("Current Jalo Session is {}", JaloSession.getCurrentSession());
        LOG.debug("It has the attributes {}", JaloSession.getCurrentSession().getAttributes().keySet());
    }

    /**
     * Returns the JWT token stored in the current Jalo session, or {@code null} if not present.
     */
    public String getJwtToken() {
        return (String) JaloSession.getCurrentSession().getAttribute(JWT_TOKEN_ATTRIBUTE);
    }

    /**
     * Returns the full SPA backoffice URL with the encoded JWT token appended as a query parameter.
     * Returns an empty string if no JWT token is available in the session.
     */
    public String getSpaBackofficeLink() {
        final String jwtToken = getJwtToken();
        if (StringUtils.isBlank(jwtToken)) {
            LOG.warn("No JWT token found in session; SPA backoffice link will be empty.");
            return StringUtils.EMPTY;
        }
        final String encodedJwtToken = URLEncoder.encode(jwtToken, StandardCharsets.UTF_8);
        return configurationService.getConfiguration().getString(URL) + "/login?jwtToken=" + encodedJwtToken;
    }
}

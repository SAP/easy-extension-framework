/*
 * Copyright (c) 2020 SAP SE or an SAP affiliate company. All rights reserved
 */
package com.sap.cx.boosters.easy.easybackoffice.widgets;

import com.hybris.cockpitng.annotations.GlobalCockpitEvent;
import com.hybris.cockpitng.core.config.CockpitConfigurationException;
import com.hybris.cockpitng.core.events.CockpitEvent;
import com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent;
import com.sap.cx.boosters.easy.easybackoffice.services.BackofficeConfigUpdateService;
import de.hybris.platform.jalo.JaloSession;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.select.annotation.WireVariable;

import com.hybris.cockpitng.util.DefaultWidgetController;

import com.sap.cx.boosters.easy.easybackoffice.services.EasybackofficeService;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;


public class EasybackofficeController extends DefaultWidgetController {
    private static final Logger LOG = LoggerFactory.getLogger(EasybackofficeController.class);

    private static final String URL = "easy.spabackoffice.url";

    @WireVariable
    private transient EasybackofficeService easybackofficeService;

    @WireVariable
    private transient ConfigurationService configurationService;

    @WireVariable
    private transient BackofficeConfigUpdateService backofficeConfigUpdateService;

    @Override
    public void initialize(final Component comp) {
        super.initialize(comp);
        LOG.info("Current Jalo Session is {}", JaloSession.getCurrentSession());
        LOG.info("Attribute Map Contains {}", JaloSession.getCurrentSession().getAttributes());
    }

    @GlobalCockpitEvent(eventName = "com.sap.cx.boosters.easy.easybackoffice.events.BackofficeConfigurationUpdateEvent", scope = CockpitEvent.APPLICATION)
    public void handleConfigurationUpdate(final CockpitEvent event) {
        BackofficeConfigurationUpdateEvent configUpdateEvent = (BackofficeConfigurationUpdateEvent) event.getData();
        try {
			String configurationPath = configUpdateEvent.getConfigurationPath();
			LOG.info("Backoffice configuration path is: {}", configurationPath);
            if(backofficeConfigUpdateService.updateConfiguration(Files.readString(Path.of(configurationPath)))){
				LOG.info("Backoffice configuration update is processed...");
			}else{
				LOG.warn("Backoffice configuration update could not be processed...");
			}
        } catch (CockpitConfigurationException | IOException e) {
            LOG.error("Error occurred while updating backoffice configurations.", e);
        }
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

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.occ.util.http;

import com.sap.cx.boosters.easyrest.util.http.EasyRestRequestHandler;
import de.hybris.platform.servicelayer.config.ConfigurationService;

public class EasyRestOccRequestHandler extends EasyRestRequestHandler {
    private ConfigurationService configurationService;

    @Override
    public String getPath() {
        var occWebRoot = getConfigurationService().getConfiguration().getString("commercewebservices.webroot");
        if (getRequest().getContextPath().equals(occWebRoot)) {
            var path = getRequest().getPathInfo();
            if (path == null) {
                return super.getPath();
            }
            if (path.startsWith("/")) {
                path = path.substring(1);
            }
            return path;
        } else {
            return super.getPath();
        }
    }

    protected ConfigurationService getConfigurationService() {
        return configurationService;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

}

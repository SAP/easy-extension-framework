/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.easybackoffice.dataaccess.facades.common;

import com.hybris.backoffice.cockpitng.dataaccess.facades.common.PlatformFacadeStrategyHandleCache;
import de.hybris.platform.servicelayer.config.ConfigurationService;

public class EasyPlatformFacadeStrategyHandleCache extends PlatformFacadeStrategyHandleCache {

    private ConfigurationService configurationService;

    @Override
    public synchronized boolean canHandle(String typeCode) {
        if (configurationService.getConfiguration().getBoolean(typeCode + ".canHandle", false)) {
            return true;
        }
        return super.canHandle(typeCode);
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }
}

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.backoffice.dataaccess.facades.common;

import com.hybris.backoffice.cockpitng.dataaccess.facades.common.PlatformFacadeStrategyHandleCache;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.servicelayer.config.ConfigurationService;

public class EasyPlatformFacadeStrategyHandleCache extends PlatformFacadeStrategyHandleCache {

    private EasyTypesRegistry easyTypesRegistry;

    @Override
    public synchronized boolean canHandle(String typeCode) {
        if (easyTypesRegistry.getEasyTypes().values().contains(typeCode)) {
            return true;
        } else {
            return super.canHandle(typeCode);
        }
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

}

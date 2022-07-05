/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.enums.CacheControl;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

public class EasyRestResponseCacheControlConfigurationHandler implements DynamicAttributeHandler<String, EasyRestModel> {
    @Override
    public String get(EasyRestModel model) {
        String formatText = null;

        final CacheControl cacheControl = model.getCacheControl();
        if (cacheControl == null) {
            return "no-cache";
        }
        final Integer cacheControlMaxAge = model.getCacheControlMaxAge();
        switch (cacheControl) {
            case PRIVATE:
                if(cacheControlMaxAge != null && cacheControlMaxAge > 0) {
                    formatText = "private, max-age="+cacheControlMaxAge;
                } else {
                    formatText = "private";
                }
                break;
            case NO_CACHE:
                formatText = "no-cache";
                break;
            case NO_STORE:
                formatText = "no-store";
                break;
            case PUBLIC:
                if(cacheControlMaxAge != null && cacheControlMaxAge > 0) {
                    formatText = "public, max-age="+cacheControlMaxAge;
                } else {
                    formatText = "public";
                }
                break;
        }

        return formatText;
    }

    @Override
    public void set(EasyRestModel model, String s) {
        throw new UnsupportedOperationException("Write is not a valid operation for this dynamic attribute");
    }
}

/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

public class EasyRestResponseCacheControlConfigurationHandler implements DynamicAttributeHandler<String, EasyRestModel> {
    @Override
    public String get(EasyRestModel model) {
        final var cacheControl = model.getCacheControl();
        if (cacheControl == null) {
            return "no-cache";
        }
        final Integer cacheControlMaxAge = model.getCacheControlMaxAge();
        return switch (cacheControl) {
            case PRIVATE -> (cacheControlMaxAge != null && cacheControlMaxAge > 0)
                    ? "private, max-age=" + cacheControlMaxAge
                    : "private";
            case NO_STORE -> "no-store";
            case PUBLIC -> (cacheControlMaxAge != null && cacheControlMaxAge > 0)
                    ? "public, max-age=" + cacheControlMaxAge
                    : "public";
            default -> "no-cache";
        };
    }

    @Override
    public void set(EasyRestModel model, String s) {
        throw new UnsupportedOperationException("Write is not a valid operation for this dynamic attribute");
    }
}

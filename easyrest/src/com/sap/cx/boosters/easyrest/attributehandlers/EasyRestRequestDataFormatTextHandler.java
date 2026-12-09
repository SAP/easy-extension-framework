/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

import jakarta.ws.rs.core.MediaType;

public class EasyRestRequestDataFormatTextHandler implements DynamicAttributeHandler<String, EasyRestModel> {

    @Override
    public String get(EasyRestModel model) {

        return switch (model.getFormat()) {
            case JSON -> MediaType.APPLICATION_JSON;
            case XML -> MediaType.APPLICATION_XML;
            case FORM -> MediaType.APPLICATION_FORM_URLENCODED;
            case MULTIPART -> MediaType.MULTIPART_FORM_DATA;
            default -> null;
        };
    }

    @Override
    public void set(EasyRestModel model, String value) {
        throw new UnsupportedOperationException("Write is not a valid operation for this dynamic attribute");
    }

}

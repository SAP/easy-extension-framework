/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.attributehandlers;

import jakarta.ws.rs.core.MediaType;

import com.sap.cx.boosters.easyrest.enums.ResponseContentType;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

public class EasyRestResponseContentTypeTextHandler implements DynamicAttributeHandler<String, EasyRestModel> {

	@Override
	public String get(EasyRestModel model) {
		String contentTypeText;
		
		ResponseContentType contentType = model.getContentType();
		if (contentType == null) {
			return null;
		}
        contentTypeText = switch (contentType) {
            case TEXT -> MediaType.TEXT_PLAIN;
            case JSON -> MediaType.APPLICATION_JSON;
            case XML -> MediaType.APPLICATION_XML;
            case HTML -> MediaType.TEXT_HTML;
            case STREAM -> MediaType.APPLICATION_OCTET_STREAM;
        };
		
		return contentTypeText;
	}

	@Override
	public void set(EasyRestModel model, String value) {
		throw new UnsupportedOperationException("Write is not a valid operation for this dynamic attribute");		
	}

}

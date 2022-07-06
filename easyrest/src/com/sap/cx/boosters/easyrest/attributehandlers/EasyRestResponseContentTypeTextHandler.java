/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.attributehandlers;

import javax.ws.rs.core.MediaType;

import com.sap.cx.boosters.easyrest.enums.ResponseContentType;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

public class EasyRestResponseContentTypeTextHandler implements DynamicAttributeHandler<String, EasyRestModel> {

	@Override
	public String get(EasyRestModel model) {
		String contentTypeText = null;
		
		ResponseContentType contentType = model.getContentType();
		if (contentType == null) {
			return null;
		}
		switch (contentType) {
        case TEXT:
        	contentTypeText = MediaType.TEXT_PLAIN;
            break;		
        case JSON:
        	contentTypeText = MediaType.APPLICATION_JSON;
            break;
        case XML:
        	contentTypeText = MediaType.APPLICATION_XML;
            break;
        case HTML:
        	contentTypeText = MediaType.TEXT_HTML;
            break;
		case STREAM:
			contentTypeText = MediaType.APPLICATION_OCTET_STREAM;
			break;
		}
		
		return contentTypeText;
	}

	@Override
	public void set(EasyRestModel model, String value) {
		throw new UnsupportedOperationException("Write is not a valid operation for this dynamic attribute");		
	}

}

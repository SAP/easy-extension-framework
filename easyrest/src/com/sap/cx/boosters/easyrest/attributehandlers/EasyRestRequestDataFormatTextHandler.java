/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;

import javax.ws.rs.core.MediaType;

public class EasyRestRequestDataFormatTextHandler implements DynamicAttributeHandler<String, EasyRestModel> {

	@Override
	public String get(EasyRestModel model) {
		String formatText;

		switch (model.getFormat()) {
        case JSON:
        	formatText = MediaType.APPLICATION_JSON;
            break;
        case XML:
        	formatText = MediaType.APPLICATION_XML;
            break;
        case FORM:
        	formatText = MediaType.APPLICATION_FORM_URLENCODED;
            break;
		case MULTIPART:
			formatText = MediaType.MULTIPART_FORM_DATA;
			break;
		default:
			formatText = null;
			break;
		}
		
		return formatText;
	}

	@Override
	public void set(EasyRestModel model, String value) {
		throw new UnsupportedOperationException("Write is not a valid operation for this dynamic attribute");		
	}

}

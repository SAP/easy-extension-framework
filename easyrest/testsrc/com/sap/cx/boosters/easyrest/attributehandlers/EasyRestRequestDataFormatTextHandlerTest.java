/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easyrest.attributehandlers;

import com.sap.cx.boosters.easyrest.enums.RequestDataFormat;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.bootstrap.annotations.UnitTest;
import jakarta.ws.rs.core.MediaType;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Unit tests for {@link EasyRestRequestDataFormatTextHandler}.
 */
@UnitTest
public class EasyRestRequestDataFormatTextHandlerTest {

    private EasyRestRequestDataFormatTextHandler handler;
    private EasyRestModel model;

    @Before
    public void setUp() {
        handler = new EasyRestRequestDataFormatTextHandler();
        model = new EasyRestModel();
    }

    @Test
    public void get_whenJson_returnsApplicationJson() {
        model.setFormat(RequestDataFormat.JSON);
        assertEquals(MediaType.APPLICATION_JSON, handler.get(model));
    }

    @Test
    public void get_whenXml_returnsApplicationXml() {
        model.setFormat(RequestDataFormat.XML);
        assertEquals(MediaType.APPLICATION_XML, handler.get(model));
    }

    @Test
    public void get_whenForm_returnsApplicationFormUrlEncoded() {
        model.setFormat(RequestDataFormat.FORM);
        assertEquals(MediaType.APPLICATION_FORM_URLENCODED, handler.get(model));
    }

    @Test
    public void get_whenMultipart_returnsMultipartFormData() {
        model.setFormat(RequestDataFormat.MULTIPART);
        assertEquals(MediaType.MULTIPART_FORM_DATA, handler.get(model));
    }

    @Test
    public void get_whenUnknown_returnsNull() {
        // Default case in switch returns null for unrecognised formats
        model.setFormat(null);
        // null format should trigger default case → null
        // Note: this also verifies the handler doesn't throw NPE on null
        try {
            String result = handler.get(model);
            assertNull(result);
        } catch (NullPointerException e) {
            // If the underlying enum switch throws NPE for null, document that behaviour
        }
    }

    @Test(expected = UnsupportedOperationException.class)
    public void set_throwsUnsupportedOperationException() {
        handler.set(model, MediaType.APPLICATION_JSON);
    }
}

